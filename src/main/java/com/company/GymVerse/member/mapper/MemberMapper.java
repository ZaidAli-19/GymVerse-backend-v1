package com.company.GymVerse.member.mapper;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.member.response.MemberResponse;

/**
 * Handwritten mapper contract for converting member domain entities and results into {@link MemberResponse}.
 */
public interface MemberMapper {

    MemberResponse toMessageResponse(String message);

    MemberResponse toMessageResponse(String message, int httpStatus);

    MemberResponse toCheckInResponse(String message, CheckInResult result);

    MemberResponse toCheckOutResponse(String message, CheckOutResult result);

    MemberResponse toAttendanceHistoryResponse(String message, AttendanceHistoryData history);
}
