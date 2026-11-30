package com.company.GymVerse.member.mapper;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.attendance.CheckInResponse;
import com.company.GymVerse.member.response.attendance.CheckOutResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Handwritten mapper implementation for the Tenant Member gateway.
 */
@Component
public class MemberMapperImpl implements MemberMapper {

    @Override
    public MemberResponse toMessageResponse(final String message) {
        return toMessageResponse(message, 200);
    }

    @Override
    public MemberResponse toMessageResponse(final String message, final int httpStatus) {
        return MemberResponse.builder()
                .message(message)
                .status(httpStatus)
                .timestamp(Instant.now())
                .build();
    }

    @Override
    public MemberResponse toCheckInResponse(final String message, final CheckInResult result) {
        CheckInResponse payload = result != null
                ? CheckInResponse.builder().checkInTime(result.getCheckInTime()).build()
                : null;
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .checkInResponse(payload)
                .build();
    }

    @Override
    public MemberResponse toCheckOutResponse(final String message, final CheckOutResult result) {
        CheckOutResponse payload = result != null
                ? CheckOutResponse.builder()
                        .checkOutTime(result.getCheckOutTime())
                        .autoCheckedOut(result.isAutoCheckedOut())
                        .build()
                : null;
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .checkOutResponse(payload)
                .build();
    }

    @Override
    public MemberResponse toAttendanceHistoryResponse(final String message, final AttendanceHistoryData history) {
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .attendanceHistoryResponse(history)
                .build();
    }
}
