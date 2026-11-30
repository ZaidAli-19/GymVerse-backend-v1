package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.models.tenant.Member;

/**
 * Reusable attendance tracking operations shared across Member and future role modules.
 */
public interface AttendanceTrackingService {

    CheckInResult checkIn(Member member, Double latitude, Double longitude);

    CheckOutResult checkOut(Member member, Double latitude, Double longitude);

    CheckOutResult autoCheckOut(Member member, Double latitude, Double longitude);

    AttendanceHistoryData fetchAttendanceHistory(Long memberId, AttendanceHistoryRange range);
}
