package com.company.GymVerse.member.request.attendance;

import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload for {@code FETCH_ATTENDANCE_HISTORY}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FetchAttendanceHistoryRequest {

    private AttendanceHistoryRange attendanceRange;
}
