package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.LiveAttendanceBroadcast;
import com.company.GymVerse.attendance.dto.LiveAttendanceEvent;
import com.company.GymVerse.attendance.dto.LiveRosterEntry;
import com.company.GymVerse.attendance.listener.LiveAttendanceTransactionalRelay;
import com.company.GymVerse.attendance.util.AttendanceHistoryCalculator;
import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidationsImpl;
import com.company.GymVerse.messaging.kafka.listeners.LiveAttendanceEventListener;
import com.company.GymVerse.models.central.GymTenant;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.repositories.central.GymTenantRepository;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.GymConfigRepository;
import com.company.GymVerse.util.GeoUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Story 6.7: Live Attendance Kafka, Redis Hash & WebSocket Broadcast Tests")
class LiveAttendancePipelineTest {

    private static final String TENANT_DB = "gym_db_live_test";
    private static final String GYM_CODE = "GOLD-01";
    private static final double GYM_LAT = 19.0760;
    private static final double GYM_LNG = 72.8777;

    private List<LiveAttendanceEvent> publishedEvents;
    private Map<String, String> redisHashStore;
    private AttendanceTrackingServiceImpl trackingService;
    private LiveAttendanceTransactionalRelay relay;
    private LiveAttendanceCacheService cacheService;
    private LiveAttendanceEventListener eventListener;
    private KafkaTemplate<String, Object> kafkaTemplate;
    private SimpMessagingTemplate messagingTemplate;
    private Member member;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        publishedEvents = new ArrayList<>();
        redisHashStore = new LinkedHashMap<>();
        List<Attendance> attendances = new ArrayList<>();
        AtomicLong seq = new AtomicLong(1L);

        GymConfig gymConfig = GymConfig.builder()
                .id(1L).latitude(GYM_LAT).longitude(GYM_LNG).radius(200.0)
                .timeZone("UTC").openingTime(LocalTime.of(5, 0)).closingTime(LocalTime.of(23, 0)).build();

        TenantUser user = TenantUser.builder()
                .id(10L).centralUserId(501L).firstName("Alice").lastName("Ray")
                .email("alice@gym.com").phoneNumber("+911234567890").build();
        member = Member.builder()
                .id(100L).user(user).gymId("MEM-100")
                .joinDate(LocalDate.now(ZoneOffset.UTC)).build();

        GymConfigRepository gymConfigRepo = (GymConfigRepository) Proxy.newProxyInstance(
                GymConfigRepository.class.getClassLoader(),
                new Class<?>[]{GymConfigRepository.class},
                (p, m, args) -> "findTopByOrderByIdAsc".equals(m.getName()) ? Optional.of(gymConfig) : null
        );
        AttendanceRepository attendanceRepo = (AttendanceRepository) Proxy.newProxyInstance(
                AttendanceRepository.class.getClassLoader(),
                new Class<?>[]{AttendanceRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "save" -> {
                        Attendance a = (Attendance) args[0];
                        if (a.getId() == null) {
                            a.setId(seq.getAndIncrement());
                            attendances.add(a);
                        }
                        yield a;
                    }
                    case "findTopByMemberIdAndStatusOrderByCheckInTimeDesc" -> attendances.stream()
                            .filter(a -> a.getMember().getId().equals(args[0]) && a.getStatus() == args[1])
                            .reduce((f, s) -> s);
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        ApplicationEventPublisher publisher = event -> {
            if (event instanceof LiveAttendanceEvent liveEvent) {
                publishedEvents.add(liveEvent);
            }
        };

        GymTenantRepository gymTenantRepository = mock(GymTenantRepository.class);
        when(gymTenantRepository.findByDbName(TENANT_DB)).thenReturn(Optional.of(
                GymTenant.builder().id(1L).gymCode(GYM_CODE).dbName(TENANT_DB).build()));

        trackingService = new AttendanceTrackingServiceImpl(
                attendanceRepo,
                new AttendanceGeofenceValidationsImpl(gymConfigRepo, attendanceRepo, new GeoUtil()),
                new AttendanceHistoryCalculator(),
                publisher,
                null,
                gymTenantRepository
        );

        kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));
        relay = new LiveAttendanceTransactionalRelay(kafkaTemplate);
        ReflectionTestUtils.setField(relay, "liveAttendanceTopic", "attendance-events");

        RedisTemplate<String, String> redisTemplate = mock(RedisTemplate.class);
        HashOperations<String, Object, Object> hashOps = mock(HashOperations.class);
        when(redisTemplate.opsForHash()).thenReturn(hashOps);
        when(redisTemplate.hasKey(anyString())).thenAnswer(inv -> !redisHashStore.isEmpty());
        doAnswer(inv -> {
            redisHashStore.put(inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(hashOps).put(anyString(), anyString(), anyString());
        doAnswer(inv -> {
            Object rawArg = inv.getArgument(1);
            if (rawArg instanceof Object[] keys) {
                long removed = 0L;
                for (Object k : keys) {
                    if (redisHashStore.remove(String.valueOf(k)) != null) {
                        removed++;
                    }
                }
                return removed;
            }
            return redisHashStore.remove(String.valueOf(rawArg)) != null ? 1L : 0L;
        }).when(hashOps).delete(anyString(), any());
        when(hashOps.size(anyString())).thenAnswer(inv -> (long) redisHashStore.size());
        when(hashOps.values(anyString())).thenAnswer(inv -> new ArrayList<>(redisHashStore.values()));

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        cacheService = new LiveAttendanceCacheService(redisTemplate, mapper);
        ReflectionTestUtils.setField(cacheService, "keyPrefix", "gymverse:live:attendance:");

        messagingTemplate = mock(SimpMessagingTemplate.class);
        eventListener = new LiveAttendanceEventListener(cacheService, messagingTemplate);

        TenantContext.setCurrentTenant(TENANT_DB);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Check-in, duplicate check-in idempotency, check-out, and auto-check-out flow through Kafka -> Redis Hash -> WebSocket")
    void fullPipelineFlow() {
        // 1. Check-in emits domain event
        trackingService.checkIn(member, GYM_LAT, GYM_LNG);
        assertThat(publishedEvents).hasSize(1);
        LiveAttendanceEvent checkInEvent = publishedEvents.get(0);
        assertThat(checkInEvent.getEventType()).isEqualTo(LiveAttendanceEvent.EventType.CHECK_IN);
        assertThat(checkInEvent.getTenantDbName()).isEqualTo(TENANT_DB);
        assertThat(checkInEvent.getGymCode()).isEqualTo(GYM_CODE);

        // 2. Relay sends to Kafka keyed by gymCode
        relay.onLiveAttendanceEvent(checkInEvent);
        verify(kafkaTemplate).send("attendance-events", GYM_CODE, checkInEvent);

        // 3. Listener updates Redis Hash and broadcasts count = 1 to /topic/live-attendance/{gymCode}
        eventListener.consumeLiveAttendanceEvent(checkInEvent);
        assertThat(cacheService.getLiveCount(TENANT_DB)).isEqualTo(1L);
        assertThat(cacheService.getLiveEntriesIfPresent(TENANT_DB)).isPresent()
                .get().asList().hasSize(1);

        // Replaying same CHECK_IN is idempotent (liveCount remains 1)
        eventListener.consumeLiveAttendanceEvent(checkInEvent);
        assertThat(cacheService.getLiveCount(TENANT_DB)).isEqualTo(1L);

        ArgumentCaptor<LiveAttendanceBroadcast> broadcastCaptor = ArgumentCaptor.forClass(LiveAttendanceBroadcast.class);
        verify(messagingTemplate, org.mockito.Mockito.times(2))
                .convertAndSend(eq("/topic/live-attendance/" + GYM_CODE), broadcastCaptor.capture());
        assertThat(broadcastCaptor.getValue().getGymCode()).isEqualTo(GYM_CODE);
        assertThat(broadcastCaptor.getValue().getLiveCount()).isEqualTo(1L);
        assertThat(broadcastCaptor.getValue().getMember().getFullName()).isEqualTo("Alice Ray");

        // 4. Check-out removes from Redis Hash and broadcasts count = 0
        trackingService.checkOut(member, GYM_LAT, GYM_LNG);
        LiveAttendanceEvent checkOutEvent = publishedEvents.get(1);
        assertThat(checkOutEvent.getEventType()).isEqualTo(LiveAttendanceEvent.EventType.CHECK_OUT);

        eventListener.consumeLiveAttendanceEvent(checkOutEvent);
        assertThat(cacheService.getLiveCount(TENANT_DB)).isZero();
        verify(messagingTemplate, org.mockito.Mockito.times(3))
                .convertAndSend(eq("/topic/live-attendance/" + GYM_CODE), broadcastCaptor.capture());
        assertThat(broadcastCaptor.getValue().getLiveCount()).isZero();
        assertThat(broadcastCaptor.getValue().getEventType()).isEqualTo(LiveAttendanceEvent.EventType.CHECK_OUT);

        // 5. Re-check-in then auto-check-out emits AUTO_CHECK_OUT
        trackingService.checkIn(member, GYM_LAT, GYM_LNG);
        trackingService.autoCheckOut(member, GYM_LAT + 0.05, GYM_LNG + 0.05);
        assertThat(publishedEvents.get(3).getEventType()).isEqualTo(LiveAttendanceEvent.EventType.AUTO_CHECK_OUT);
        eventListener.consumeLiveAttendanceEvent(LiveAttendanceEvent.builder()
                .tenantDbName(TENANT_DB)
                .gymCode(GYM_CODE)
                .eventType(LiveAttendanceEvent.EventType.CHECK_IN)
                .memberId(100L).gymId("MEM-100").fullName("Alice Ray").checkInTime(Instant.now()).build());
        assertThat(cacheService.getLiveCount(TENANT_DB)).isEqualTo(1L);
        eventListener.consumeLiveAttendanceEvent(publishedEvents.get(3));
        assertThat(cacheService.getLiveCount(TENANT_DB)).isZero();
    }
}
