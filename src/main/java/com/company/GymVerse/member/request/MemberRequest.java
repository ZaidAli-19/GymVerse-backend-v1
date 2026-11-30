package com.company.GymVerse.member.request;

import com.company.GymVerse.member.request.attendance.FetchAttendanceHistoryRequest;
import com.company.GymVerse.member.request.attendance.GeoCoordinatesRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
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
}
