package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * Domain/Kafka event emitted after attendance state transitions ({@code CHECK_IN}, {@code CHECK_OUT},
 * {@code AUTO_CHECK_OUT}) commit to the tenant database.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveAttendanceEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public enum EventType {
        CHECK_IN,
        CHECK_OUT,
        AUTO_CHECK_OUT
    }

    private String tenantDbName;
    private String gymCode;
    private EventType eventType;
    private Long memberId;
    private String gymId;
    private String fullName;
    private String email;
    private String phoneNumber;
    private Instant checkInTime;

    @Builder.Default
    private Instant occurredAt = Instant.now();
}
