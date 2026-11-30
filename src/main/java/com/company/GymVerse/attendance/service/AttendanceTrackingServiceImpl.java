package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.attendance.util.AttendanceHistoryCalculator;
import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Reusable geofence attendance tracking and history service implementation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceTrackingServiceImpl implements AttendanceTrackingService {

    private final AttendanceRepository attendanceRepository;
    private final AttendanceGeofenceValidations geofenceValidations;
    private final AttendanceHistoryCalculator historyCalculator;

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public CheckInResult checkIn(final Member member, final Double latitude, final Double longitude) {
        if (member == null || member.getId() == null) {
            throw new BadRequestException("Member is required for check-in");
        }

        GymConfig gymConfig = geofenceValidations.validateInsideGym(latitude, longitude, "User is outside gym radius");
        geofenceValidations.validateNoActiveSession(member.getId());

        ZoneId zoneId = geofenceValidations.resolveZoneId(gymConfig);
        LocalDate today = LocalDate.now(zoneId);
        Instant now = Instant.now();

        Attendance attendance = Attendance.builder()
                .member(member)
                .date(today)
                .checkInTime(now)
                .status(AttendanceStatus.PRESENT)
                .autoCheckedOut(false)
                .build();

        Attendance saved = attendanceRepository.save(attendance);
        log.info("Member {} checked in at {}", member.getId(), now);

        return CheckInResult.builder()
                .attendanceId(saved.getId())
                .memberId(member.getId())
                .date(saved.getDate())
                .checkInTime(saved.getCheckInTime())
                .build();
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public CheckOutResult checkOut(final Member member, final Double latitude, final Double longitude) {
        if (member == null || member.getId() == null) {
            throw new BadRequestException("Member is required for check-out");
        }

        geofenceValidations.validateInsideGym(latitude, longitude, "Checkout only allowed inside gym radius");
        Attendance attendance = geofenceValidations.validateActiveSession(member.getId());

        Instant now = Instant.now();
        attendance.setCheckOutTime(now);
        attendance.setStatus(AttendanceStatus.CHECKED_OUT);
        attendance.setAutoCheckedOut(false);

        Attendance saved = attendanceRepository.save(attendance);
        log.info("Member {} checked out manually at {}", member.getId(), now);

        return CheckOutResult.builder()
                .attendanceId(saved.getId())
                .memberId(member.getId())
                .date(saved.getDate())
                .checkOutTime(saved.getCheckOutTime())
                .autoCheckedOut(false)
                .build();
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public CheckOutResult autoCheckOut(final Member member, final Double latitude, final Double longitude) {
        if (member == null || member.getId() == null) {
            throw new BadRequestException("Member is required for auto check-out");
        }

        geofenceValidations.validateOutsideGym(latitude, longitude, "User is still inside gym radius");
        Attendance attendance = geofenceValidations.validateActiveSession(member.getId());

        Instant now = Instant.now();
        attendance.setCheckOutTime(now);
        attendance.setStatus(AttendanceStatus.AUTO_CHECKED_OUT);
        attendance.setAutoCheckedOut(true);

        Attendance saved = attendanceRepository.save(attendance);
        log.info("Member {} auto checked out at {}", member.getId(), now);

        return CheckOutResult.builder()
                .attendanceId(saved.getId())
                .memberId(member.getId())
                .date(saved.getDate())
                .checkOutTime(saved.getCheckOutTime())
                .autoCheckedOut(true)
                .build();
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public AttendanceHistoryData fetchAttendanceHistory(final Long memberId, final AttendanceHistoryRange range) {
        if (memberId == null) {
            throw new BadRequestException("Member ID is required");
        }
        if (range == null) {
            throw new BadRequestException("Attendance range is required");
        }

        ZoneId zoneId = geofenceValidations.resolveGymZoneId();
        LocalDate today = LocalDate.now(zoneId);
        AttendanceHistoryCalculator.DateWindow window = historyCalculator.resolveWindow(range, today);

        List<Attendance> attendances = attendanceRepository.findByMemberIdAndDateBetweenOrderByDateAsc(
                memberId,
                window.startDate(),
                window.endDate()
        );

        return historyCalculator.buildHistory(
                range,
                window.startDate(),
                window.endDate(),
                today,
                zoneId,
                attendances
        );
    }
}
