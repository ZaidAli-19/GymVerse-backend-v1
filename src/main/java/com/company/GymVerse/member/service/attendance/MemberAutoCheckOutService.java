package com.company.GymVerse.member.service.attendance;

import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.attendance.service.AttendanceTrackingService;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.FriendStreakHook;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.attendance.GeoCoordinatesRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.Member;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Thin member gateway service for {@code AUTO_CHECK_OUT}, delegating geofence exit tracking to {@link AttendanceTrackingService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberAutoCheckOutService implements MemberOperation {

    private final AttendanceTrackingService attendanceTrackingService;
    private final FriendStreakHook friendStreakHook;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.AUTO_CHECK_OUT;
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing AUTO_CHECK_OUT operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        GeoCoordinatesRequest coords = validations.validateCoordinatesRequest(request.getAutoCheckOutRequest());

        Member member = memberContextHelper.resolveCurrentMember();
        CheckOutResult result = attendanceTrackingService.autoCheckOut(member, coords.getLatitude(), coords.getLongitude());
        friendStreakHook.onMemberCheckOut(member.getId(), result.getDate());

        return mapper.toCheckOutResponse("Auto checked out successfully", result);
    }
}
