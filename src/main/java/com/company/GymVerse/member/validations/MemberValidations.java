package com.company.GymVerse.member.validations;

import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.attendance.FetchAttendanceHistoryRequest;
import com.company.GymVerse.member.request.attendance.GeoCoordinatesRequest;

/**
 * Validation and RBAC boundary for tenant-scoped member gateway operations.
 */
public interface MemberValidations {

    void validateMemberContext();

    void validateRequest(MemberRequest request);

    GeoCoordinatesRequest validateCoordinatesRequest(GeoCoordinatesRequest payload);

    AttendanceHistoryRange validateFetchAttendanceHistory(FetchAttendanceHistoryRequest payload);
}
