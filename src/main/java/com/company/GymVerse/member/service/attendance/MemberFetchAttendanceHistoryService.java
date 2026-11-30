package com.company.GymVerse.member.service.attendance;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.attendance.service.AttendanceTrackingService;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.Member;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Thin member gateway service for {@code FETCH_ATTENDANCE_HISTORY}, delegating analytics to {@link AttendanceTrackingService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberFetchAttendanceHistoryService implements MemberOperation {

    private final AttendanceTrackingService attendanceTrackingService;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.FETCH_ATTENDANCE_HISTORY;
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing FETCH_ATTENDANCE_HISTORY operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        AttendanceHistoryRange range = validations.validateFetchAttendanceHistory(
                request.getFetchAttendanceHistoryRequest()
        );

        Member member = memberContextHelper.resolveCurrentMember();
        AttendanceHistoryData history = attendanceTrackingService.fetchAttendanceHistory(member.getId(), range);

        return mapper.toAttendanceHistoryResponse("Attendance history fetched successfully", history);
    }
}
