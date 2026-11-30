package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Monthly breakdown item returned for {@code YEAR} attendance history queries.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyAttendanceData {

    private String month;
    private long present;
    private long totalDays;
    private int percentage;
}
