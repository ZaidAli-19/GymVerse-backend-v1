package com.company.GymVerse.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Weekly breakdown item returned for {@code MONTH} attendance history queries.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WeeklyAttendanceData {

    private String weekName;
    private long present;
    private long absent;
    private long restDays;
    private int percentage;
    private String averageSession;
}
