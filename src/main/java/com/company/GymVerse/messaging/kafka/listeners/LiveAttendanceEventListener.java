package com.company.GymVerse.messaging.kafka.listeners;

import com.company.GymVerse.attendance.dto.LiveAttendanceBroadcast;
import com.company.GymVerse.attendance.dto.LiveAttendanceEvent;
import com.company.GymVerse.attendance.dto.LiveRosterEntry;
import com.company.GymVerse.attendance.service.LiveAttendanceCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumes {@link LiveAttendanceEvent} messages from Kafka, updates the tenant-scoped Redis Hash
 * live attendance store, and broadcasts the updated live count via {@link SimpMessagingTemplate}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LiveAttendanceEventListener {

    public static final String LIVE_ATTENDANCE_TOPIC_PREFIX = "/topic/live-attendance/";

    private final LiveAttendanceCacheService cacheService;
    private final SimpMessagingTemplate messagingTemplate;

    @KafkaListener(
            topics = "${gymverse.kafka.topics.live-attendance:attendance-events}",
            groupId = "${gymverse.kafka.consumer.live-attendance-group:live-attendance-group}"
    )
    public void consumeLiveAttendanceEvent(final LiveAttendanceEvent event) {
        if (event == null || event.getTenantDbName() == null || event.getTenantDbName().isBlank()) {
            return;
        }

        LiveRosterEntry entry = LiveRosterEntry.builder()
                .memberId(event.getMemberId())
                .gymId(event.getGymId())
                .fullName(event.getFullName())
                .email(event.getEmail())
                .phoneNumber(event.getPhoneNumber())
                .checkInTime(event.getCheckInTime())
                .elapsedMinutes(0L)
                .build();

        if (event.getEventType() == LiveAttendanceEvent.EventType.CHECK_IN) {
            cacheService.recordCheckIn(event.getTenantDbName(), entry);
        } else {
            cacheService.recordCheckOut(event.getTenantDbName(), event.getMemberId());
        }

        long liveCount = cacheService.getLiveCount(event.getTenantDbName());
        String routeCode = (event.getGymCode() != null && !event.getGymCode().isBlank())
                ? event.getGymCode()
                : event.getTenantDbName();

        LiveAttendanceBroadcast broadcast = LiveAttendanceBroadcast.builder()
                .gymCode(routeCode)
                .eventType(event.getEventType())
                .liveCount(liveCount)
                .member(entry)
                .timestamp(event.getOccurredAt() != null ? event.getOccurredAt() : Instant.now())
                .build();

        String destination = LIVE_ATTENDANCE_TOPIC_PREFIX + routeCode;
        messagingTemplate.convertAndSend(destination, broadcast);
        log.debug("Broadcasted {} event for gymCode={} memberId={} liveCount={} to {}",
                event.getEventType(), routeCode, event.getMemberId(), liveCount, destination);
    }
}
