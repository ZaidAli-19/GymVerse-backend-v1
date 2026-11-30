package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Daily breakdown item returned for {@code WEEK} attendance history queries.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyAttendanceData {

    private String day;
    private String date;
    private String status;
    private String checkInTime;
    private String checkOutTime;
    private String duration;
}
