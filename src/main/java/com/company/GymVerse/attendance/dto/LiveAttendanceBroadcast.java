package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Real-time WebSocket payload pushed to {@code /topic/live-attendance/{tenantDbName}}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveAttendanceBroadcast {

    private String tenantDbName;
    private LiveAttendanceEvent.EventType eventType;
    private long liveCount;
    private LiveRosterEntry member;

    @Builder.Default
    private Instant timestamp = Instant.now();
}
