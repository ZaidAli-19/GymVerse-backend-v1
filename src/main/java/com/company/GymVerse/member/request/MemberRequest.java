package com.company.GymVerse.member.request;

import com.company.GymVerse.member.request.attendance.FetchAttendanceHistoryRequest;
import com.company.GymVerse.member.request.attendance.GeoCoordinatesRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.request.friendship.CustomFriendNameRequest;
import com.company.GymVerse.member.request.friendship.FriendTargetRequest;
import com.company.GymVerse.member.request.friendship.SearchMemberRequest;
import com.company.GymVerse.member.request.membership.FetchMemberPlansRequest;
import com.company.GymVerse.member.request.membership.RequestMembershipRequest;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Unified request envelope for all tenant-scoped member operations on {@code /api/member}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberRequest {

    @JsonAlias({"requestType", "memberRequestType"})
    private MemberRequestType memberRequestType;

    @JsonAlias({"checkIn", "checkInRequest"})
    private GeoCoordinatesRequest checkInRequest;

    @JsonAlias({"checkOut", "checkOutRequest"})
    private GeoCoordinatesRequest checkOutRequest;

    @JsonAlias({"autoCheckOut", "autoCheckOutRequest"})
    private GeoCoordinatesRequest autoCheckOutRequest;

    @JsonAlias({"fetchAttendanceHistory", "attendanceHistory", "fetchAttendanceHistoryRequest"})
    private FetchAttendanceHistoryRequest fetchAttendanceHistoryRequest;

    @JsonAlias({"searchMember", "searchMemberRequest"})
    private SearchMemberRequest searchMemberRequest;

    @JsonAlias({"sendFriend", "sendFriendRequest"})
    private FriendTargetRequest sendFriendRequest;

    @JsonAlias({"acceptFriend", "acceptFriendRequest"})
    private FriendTargetRequest acceptFriendRequest;

    @JsonAlias({"rejectFriend", "rejectFriendRequest"})
    private FriendTargetRequest rejectFriendRequest;

    @JsonAlias({"removeFriend", "removedFriendRequest", "removeFriendRequest"})
    private FriendTargetRequest removeFriendRequest;

    @JsonAlias({"addCustomName", "customNameRequest", "addCustomNameRequest"})
    private CustomFriendNameRequest addCustomNameRequest;

    @JsonAlias({"friendDetail", "getFriendDetailRequest", "friendDetailRequest"})
    private FriendTargetRequest friendDetailRequest;

    @JsonAlias({"requestMembership", "membershipRequest", "requestMembershipRequest"})
    private RequestMembershipRequest requestMembershipRequest;

    @JsonAlias({"fetchPlans", "plansFilter", "fetchPlansRequest"})
    private FetchMemberPlansRequest fetchPlansRequest;
}
