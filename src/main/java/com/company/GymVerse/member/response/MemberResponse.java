package com.company.GymVerse.member.response;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.member.response.attendance.CheckInResponse;
import com.company.GymVerse.member.response.attendance.CheckOutResponse;
import com.company.GymVerse.member.response.friendship.FriendDetailDto;
import com.company.GymVerse.member.response.friendship.FriendRequestsResponse;
import com.company.GymVerse.member.response.friendship.FriendsDashboardResponse;
import com.company.GymVerse.member.response.friendship.SearchMembersResponse;
import com.company.GymVerse.member.response.membership.CurrentMembershipResponse;
import com.company.GymVerse.member.response.membership.MemberPlanCatalogResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Unified response envelope for all tenant-scoped member operations on {@code /api/member}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MemberResponse {

    private String message;

    @Builder.Default
    private int status = 200;

    @Builder.Default
    private Instant timestamp = Instant.now();

    private CheckInResponse checkInResponse;
    private CheckOutResponse checkOutResponse;
    private AttendanceHistoryData attendanceHistoryResponse;
    private SearchMembersResponse searchMembersResponse;
    private FriendRequestsResponse friendRequestsResponse;
    private FriendsDashboardResponse friendsDashboardResponse;
    private FriendDetailDto friendDetailResponse;
    private CurrentMembershipResponse currentMembershipResponse;
    private MemberPlanCatalogResponse planCatalogResponse;
}
