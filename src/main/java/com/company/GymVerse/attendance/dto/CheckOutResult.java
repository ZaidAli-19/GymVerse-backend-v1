package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Reusable result returned by {@code AttendanceTrackingService.checkOut} and {@code autoCheckOut}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckOutResult {

    private Long attendanceId;
    private Long memberId;
    private LocalDate date;
    private Instant checkOutTime;
    private boolean autoCheckedOut;
}
