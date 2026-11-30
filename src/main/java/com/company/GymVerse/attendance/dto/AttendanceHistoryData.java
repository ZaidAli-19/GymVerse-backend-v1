package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Aggregated attendance history summary and period breakdown.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceHistoryData {

    private String range;
    private int percentage;
    private long present;
    private long absent;
    private long restDays;
    private String averageSession;
    private String totalHours;
    private long currentStreak;
    private long bestStreak;

    private List<DailyAttendanceData> dailyBreakdown;
    private List<WeeklyAttendanceData> weeklyBreakdown;
    private List<MonthlyAttendanceData> monthlyBreakdown;
}
