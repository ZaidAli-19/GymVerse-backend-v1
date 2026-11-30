package com.company.GymVerse.member.validations;

import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.attendance.FetchAttendanceHistoryRequest;
import com.company.GymVerse.member.request.attendance.GeoCoordinatesRequest;
import com.company.GymVerse.member.request.friendship.CustomFriendNameRequest;
import com.company.GymVerse.member.request.friendship.SearchMemberRequest;
import com.company.GymVerse.member.request.membership.RequestMembershipRequest;

/**
 * Validation and RBAC boundary for tenant-scoped member gateway operations.
 */
public interface MemberValidations {

    void validateMemberContext();

    void validateRequest(MemberRequest request);

    GeoCoordinatesRequest validateCoordinatesRequest(GeoCoordinatesRequest payload);

    AttendanceHistoryRange validateFetchAttendanceHistory(FetchAttendanceHistoryRequest payload);

    String validateSearchQuery(SearchMemberRequest payload);

    Long validateTargetMemberId(Long memberId, String errorMessage);

    CustomFriendNameRequest validateCustomFriendName(CustomFriendNameRequest payload);

    RequestMembershipRequest validateRequestMembership(RequestMembershipRequest payload);
}
