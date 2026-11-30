package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.LiveAttendanceSummary;
import com.company.GymVerse.attendance.dto.LiveRosterEntry;
import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MemberMembership;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.models.tenant.PlanTier;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.models.tenant.enums.PlanTheme;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.MemberMembershipRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Story 6.8: Redis-First AttendanceQueryServiceImpl Hybrid Fallback & Batch Lookup Tests")
class AttendanceQueryRedisHybridTest {

    private static final String TENANT_DB = "gym_db_hybrid_test";

    private AttendanceRepository attendanceRepository;
    private MemberRepository memberRepository;
    private MemberMembershipRepository membershipRepository;
    private LiveAttendanceCacheService cacheService;
    private AttendanceQueryServiceImpl queryService;
    private Map<String, String> redisHashStore;
    private Member alice;
    private MemberMembership aliceMembership;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisHashStore = new LinkedHashMap<>();
        attendanceRepository = mock(AttendanceRepository.class);
        memberRepository = mock(MemberRepository.class);
        membershipRepository = mock(MemberMembershipRepository.class);

        AttendanceGeofenceValidations geofenceValidations = new AttendanceGeofenceValidations() {
            @Override public GymConfig validateInsideGym(Double lat, Double lng, String msg) { return null; }
            @Override public GymConfig validateOutsideGym(Double lat, Double lng, String msg) { return null; }
            @Override public void validateNoActiveSession(Long memberId) {}
            @Override public Attendance validateActiveSession(Long memberId) { return null; }
            @Override public ZoneId resolveGymZoneId() { return ZoneOffset.UTC; }
            @Override public ZoneId resolveZoneId(GymConfig gymConfig) { return ZoneOffset.UTC; }
        };

        RedisTemplate<String, String> redisTemplate = mock(RedisTemplate.class);
        HashOperations<String, Object, Object> hashOps = mock(HashOperations.class);
        when(redisTemplate.opsForHash()).thenReturn(hashOps);
        when(redisTemplate.hasKey(anyString())).thenAnswer(inv -> !redisHashStore.isEmpty());
        doAnswer(inv -> {
            redisHashStore.put(inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(hashOps).put(anyString(), anyString(), anyString());
        doAnswer(inv -> {
            Map<String, String> map = inv.getArgument(1);
            redisHashStore.putAll(map);
            return null;
        }).when(hashOps).putAll(anyString(), anyMap());
        when(hashOps.values(anyString())).thenAnswer(inv -> new ArrayList<>(redisHashStore.values()));

        cacheService = new LiveAttendanceCacheService(redisTemplate, new ObjectMapper().registerModule(new JavaTimeModule()));
        ReflectionTestUtils.setField(cacheService, "keyPrefix", "gymverse:live:attendance:");

        queryService = new AttendanceQueryServiceImpl(
                attendanceRepository,
                memberRepository,
                membershipRepository,
                geofenceValidations,
                cacheService
        );

        TenantUser user = TenantUser.builder()
                .id(10L).firstName("Alice").lastName("Ray").email("alice@gym.com").phoneNumber("555-0100").build();
        alice = Member.builder()
                .id(1L).user(user).gymId("MEM-001").type(MemberType.REGULAR).build();
        PlanTier elite = PlanTier.builder().id(1L).name("ELITE").themeKey(PlanTheme.GOLDEN).build();
        MembershipPlan plan = MembershipPlan.builder().id(1L).name("Elite Monthly").planTier(elite).trial(false).build();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        aliceMembership = MemberMembership.builder()
                .id(1L).member(alice).plan(plan)
                .startDate(today.minusDays(5)).endDate(today.plusDays(10)).active(true).trial(false).build();

        when(memberRepository.findByIdIn(Set.of(1L))).thenReturn(List.of(alice));
        when(membershipRepository.findAllWithPlanByMemberIdIn(Set.of(1L))).thenReturn(List.of(aliceMembership));

        TenantContext.setCurrentTenant(TENANT_DB);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Serves live IDs, summary, and roster from Redis without hitting Attendance SQL on cache hit")
    void servesFromRedisOnCacheHit() {
        cacheService.recordCheckIn(TENANT_DB, LiveRosterEntry.builder()
                .memberId(1L)
                .gymId("MEM-001")
                .fullName("Alice Ray")
                .email("alice@gym.com")
                .phoneNumber("555-0100")
                .checkInTime(Instant.now().minusSeconds(300))
                .build());

        assertThat(queryService.getLiveMemberIds()).containsExactly(1L);

        LiveAttendanceSummary summary = queryService.getLiveAttendanceSummary(LocalDate.now(ZoneOffset.UTC).plusDays(14));
        assertThat(summary.getLiveMembersCount()).isEqualTo(1L);
        assertThat(summary.getLiveExpiringSoonCount()).isEqualTo(1L);
        assertThat(summary.getAvgTimeSpentMinutes()).isGreaterThanOrEqualTo(5.0);

        Page<LiveRosterEntry> roster = queryService.getLiveRoster("Alice", "ALL", PageRequest.of(0, 10));
        assertThat(roster.getTotalElements()).isEqualTo(1L);
        assertThat(roster.getContent().get(0).getTierName()).isEqualTo("ELITE");
        assertThat(roster.getContent().get(0).getElapsedMinutes()).isGreaterThanOrEqualTo(5L);

        verify(attendanceRepository, never()).findByStatusWithMemberAndUserOrderByCheckInTimeDesc(any());
    }

    @Test
    @DisplayName("Falls back to MySQL on cold Redis and warms cache for subsequent reads")
    void fallsBackToMysqlAndWarmsRedis() {
        Attendance activeSession = Attendance.builder()
                .id(99L).member(alice).status(AttendanceStatus.PRESENT)
                .checkInTime(Instant.now().minusSeconds(120)).build();
        when(attendanceRepository.findByStatusWithMemberAndUserOrderByCheckInTimeDesc(AttendanceStatus.PRESENT))
                .thenReturn(List.of(activeSession));

        // 1st call misses Redis -> queries MySQL and warms Redis
        assertThat(queryService.getLiveMemberIds()).containsExactly(1L);
        assertThat(redisHashStore).containsKey("1");

        // 2nd call hits Redis -> no additional MySQL Attendance query
        assertThat(queryService.getLiveMemberIds()).containsExactly(1L);
        verify(attendanceRepository, times(1)).findByStatusWithMemberAndUserOrderByCheckInTimeDesc(AttendanceStatus.PRESENT);
    }

    @Test
    @DisplayName("Batches checked-in-today lookup in a single repository call")
    void batchesCheckedInTodayMemberIds() {
        when(attendanceRepository.findCheckedInTodayOrLiveMemberIds(
                List.of(1L, 2L), LocalDate.now(ZoneOffset.UTC), AttendanceStatus.PRESENT))
                .thenReturn(Set.of(1L));

        Set<Long> result = queryService.getCheckedInTodayMemberIds(List.of(1L, 2L));
        assertThat(result).containsExactly(1L);
        verify(attendanceRepository, times(1))
                .findCheckedInTodayOrLiveMemberIds(List.of(1L, 2L), LocalDate.now(ZoneOffset.UTC), AttendanceStatus.PRESENT);
    }
}
