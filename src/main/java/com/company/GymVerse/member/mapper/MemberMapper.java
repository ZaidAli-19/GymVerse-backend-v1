package com.company.GymVerse.member.mapper;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.member.helper.FriendStreakStats;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.friendship.FriendDetailDto;
import com.company.GymVerse.member.response.friendship.FriendDto;
import com.company.GymVerse.member.response.friendship.MemberData;
import com.company.GymVerse.member.response.membership.CurrentMembershipResponse;
import com.company.GymVerse.member.response.membership.MemberPlanItemResponse;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MembershipPlan;

import java.time.LocalDate;
import java.util.List;

/**
 * Handwritten mapper contract for converting member domain entities and results into {@link MemberResponse}.
 */
public interface MemberMapper {

    MemberResponse toMessageResponse(String message);

    MemberResponse toMessageResponse(String message, int httpStatus);

    MemberResponse toCheckInResponse(String message, CheckInResult result);

    MemberResponse toCheckOutResponse(String message, CheckOutResult result);

    MemberResponse toAttendanceHistoryResponse(String message, AttendanceHistoryData history);

    MemberData toMemberData(Member member);

    MemberResponse toSearchMembersResponse(String message, List<MemberData> members);

    FriendDto toFriendRequestItem(Member member);

    FriendDto toFriendSummary(
            Member friendMember,
            String customName,
            boolean inGymNow,
            FriendStreakStats stats
    );

    MemberResponse toFriendRequestsResponse(
            String message,
            List<FriendDto> receivedRequests,
            List<FriendDto> sentRequests
    );

    MemberResponse toFriendsDashboardResponse(
            String message,
            long receivedCount,
            long sentCount,
            List<FriendDto> friends
    );

    MemberResponse toFriendDetailResponse(
            String message,
            Member friendMember,
            String customName,
            boolean inGymNow,
            FriendStreakStats stats,
            double avgPerWeek,
            LocalDate friendsSince
    );

    MemberResponse toCurrentMembershipResponse(String message, CurrentMembershipResponse currentMembership);

    MemberPlanItemResponse toMemberPlanItem(MembershipPlan plan);

    MemberResponse toPlanCatalogResponse(String message, List<MembershipPlan> plans);
}
