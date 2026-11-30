package com.company.GymVerse.member.mapper;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.attendance.CheckInResponse;
import com.company.GymVerse.member.response.attendance.CheckOutResponse;
import com.company.GymVerse.member.response.friendship.MemberData;
import com.company.GymVerse.member.response.friendship.SearchMembersResponse;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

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

    @Override
    public MemberData toMemberData(final Member member) {
        if (member == null) {
            return null;
        }
        TenantUser user = member.getUser();
        String fullName = buildFullName(user);
        return MemberData.builder()
                .name(fullName)
                .memberId(member.getId() != null ? member.getId().toString() : null)
                .gymId(member.getGymId())
                .userId(user != null && user.getId() != null ? user.getId().toString() : null)
                .email(user != null ? user.getEmail() : null)
                .build();
    }

    @Override
    public MemberResponse toSearchMembersResponse(final String message, final List<MemberData> members) {
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .searchMembersResponse(SearchMembersResponse.builder()
                        .members(members != null ? members : Collections.emptyList())
                        .build())
                .build();
    }

    protected String buildFullName(final TenantUser user) {
        if (user == null) {
            return null;
        }
        String first = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String last = user.getLastName() != null ? user.getLastName().trim() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? null : combined;
    }
}
