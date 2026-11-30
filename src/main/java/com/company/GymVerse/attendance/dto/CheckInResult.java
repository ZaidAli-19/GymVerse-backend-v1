package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Reusable result returned by {@code AttendanceTrackingService.checkIn}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckInResult {

    private Long attendanceId;
    private Long memberId;
    private LocalDate date;
    private Instant checkInTime;
}
