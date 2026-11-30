package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.attendance.util.AttendanceHistoryCalculator;
import com.company.GymVerse.util.GeoUtil;
import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidationsImpl;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ConflictException;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.GymConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Story 6.1: Reusable Attendance Tracking & Geofence Unit Tests")
class AttendanceTrackingServiceTest {

    private static final double GYM_LAT = 19.0760;
    private static final double GYM_LNG = 72.8777;
    private static final double GYM_RADIUS_METERS = 150.0;

    private List<Attendance> storedAttendances;
    private AtomicLong sequence;
    private GymConfig gymConfig;
    private Member member;
    private AttendanceTrackingService trackingService;

    @BeforeEach
    void setUp() {
        storedAttendances = new ArrayList<>();
        sequence = new AtomicLong(1L);
        gymConfig = GymConfig.builder()
                .id(1L)
                .latitude(GYM_LAT)
                .longitude(GYM_LNG)
                .radius(GYM_RADIUS_METERS)
                .timeZone("UTC")
                .openingTime(LocalTime.of(6, 0))
                .closingTime(LocalTime.of(22, 0))
                .build();

        TenantUser user = TenantUser.builder()
                .id(10L)
                .centralUserId(501L)
                .firstName("Alex")
                .lastName("Mercer")
                .email("alex@gym.com")
                .build();
        member = Member.builder()
                .id(100L)
                .user(user)
                .joinDate(LocalDate.now(ZoneOffset.UTC).minusDays(30))
                .gymId("MEM-100")
                .build();

        GymConfigRepository gymConfigRepo = (GymConfigRepository) Proxy.newProxyInstance(
                GymConfigRepository.class.getClassLoader(),
                new Class<?>[]{GymConfigRepository.class},
                (p, m, args) -> "findTopByOrderByIdAsc".equals(m.getName()) ? Optional.of(gymConfig) : null
        );

        AttendanceRepository attendanceRepo = (AttendanceRepository) Proxy.newProxyInstance(
                AttendanceRepository.class.getClassLoader(),
                new Class<?>[]{AttendanceRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "save" -> {
                        Attendance att = (Attendance) args[0];
                        if (att.getId() == null) {
                            att.setId(sequence.getAndIncrement());
                            storedAttendances.add(att);
                        }
                        yield att;
                    }
                    case "findTopByMemberIdAndStatusOrderByCheckInTimeDesc" -> {
                        Long memberId = (Long) args[0];
                        AttendanceStatus status = (AttendanceStatus) args[1];
                        yield storedAttendances.stream()
                                .filter(a -> a.getMember().getId().equals(memberId) && a.getStatus() == status)
                                .reduce((first, second) -> second);
                    }
                    case "findByMemberIdAndDateBetweenOrderByDateAsc" -> {
                        Long memberId = (Long) args[0];
                        LocalDate start = (LocalDate) args[1];
                        LocalDate end = (LocalDate) args[2];
                        yield storedAttendances.stream()
                                .filter(a -> a.getMember().getId().equals(memberId)
                                        && !a.getDate().isBefore(start)
                                        && !a.getDate().isAfter(end))
                                .toList();
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        GeoUtil geoUtil = new GeoUtil();
        AttendanceGeofenceValidationsImpl validations = new AttendanceGeofenceValidationsImpl(
                gymConfigRepo, attendanceRepo, geoUtil
        );
        AttendanceHistoryCalculator calculator = new AttendanceHistoryCalculator();
        trackingService = new AttendanceTrackingServiceImpl(attendanceRepo, validations, calculator);
    }

    @Test
    @DisplayName("checkIn succeeds inside geofence, blocks duplicate active session, and supports manual & auto checkOut")
    void checkInCheckOutAndAutoCheckOutLifecycle() {
        // Outside geofence (~11 km away)
        assertThatThrownBy(() -> trackingService.checkIn(member, 19.1760, 72.8777))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("outside gym radius");

        // Null coordinates
        assertThatThrownBy(() -> trackingService.checkIn(member, null, GYM_LNG))
                .isInstanceOf(BadRequestException.class);

        // Check in inside radius
        CheckInResult checkIn = trackingService.checkIn(member, GYM_LAT, GYM_LNG);
        assertThat(checkIn.getAttendanceId()).isNotNull();
        assertThat(checkIn.getCheckInTime()).isNotNull();
        assertThat(storedAttendances).hasSize(1);
        assertThat(storedAttendances.get(0).getStatus()).isEqualTo(AttendanceStatus.PRESENT);

        // Duplicate check-in throws ConflictException
        assertThatThrownBy(() -> trackingService.checkIn(member, GYM_LAT, GYM_LNG))
                .isInstanceOf(ConflictException.class);

        // Manual check-out blocked outside radius
        assertThatThrownBy(() -> trackingService.checkOut(member, 19.1760, 72.8777))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("inside gym radius");

        // Auto check-out blocked while still inside radius
        assertThatThrownBy(() -> trackingService.autoCheckOut(member, GYM_LAT, GYM_LNG))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("still inside gym radius");

        // Manual check-out succeeds inside radius
        CheckOutResult manualOut = trackingService.checkOut(member, GYM_LAT, GYM_LNG);
        assertThat(manualOut.isAutoCheckedOut()).isFalse();
        assertThat(manualOut.getCheckOutTime()).isNotNull();
        assertThat(storedAttendances.get(0).getStatus()).isEqualTo(AttendanceStatus.CHECKED_OUT);

        // Check in again and auto check-out outside radius
        trackingService.checkIn(member, GYM_LAT, GYM_LNG);
        CheckOutResult autoOut = trackingService.autoCheckOut(member, 19.1760, 72.8777);
        assertThat(autoOut.isAutoCheckedOut()).isTrue();
        assertThat(storedAttendances.get(1).getStatus()).isEqualTo(AttendanceStatus.AUTO_CHECKED_OUT);
        assertThat(storedAttendances.get(1).isAutoCheckedOut()).isTrue();
    }

    @Test
    @DisplayName("fetchAttendanceHistory computes WEEK, MONTH, and YEAR breakdowns and durations")
    void fetchAttendanceHistoryAllRanges() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant start = Instant.now().minus(Duration.ofMinutes(90));
        Instant end = Instant.now();

        storedAttendances.add(Attendance.builder()
                .id(1L)
                .member(member)
                .date(today)
                .checkInTime(start)
                .checkOutTime(end)
                .status(AttendanceStatus.CHECKED_OUT)
                .autoCheckedOut(false)
                .build());

        AttendanceHistoryData week = trackingService.fetchAttendanceHistory(member.getId(), AttendanceHistoryRange.WEEK);
        assertThat(week.getRange()).isEqualTo("WEEK");
        assertThat(week.getPresent()).isEqualTo(1L);
        assertThat(week.getTotalHours()).isEqualTo("1h 30m");
        assertThat(week.getAverageSession()).isEqualTo("1h 30m");
        assertThat(week.getCurrentStreak()).isEqualTo(1L);
        assertThat(week.getDailyBreakdown()).hasSize(7);

        AttendanceHistoryData month = trackingService.fetchAttendanceHistory(member.getId(), AttendanceHistoryRange.MONTH);
        assertThat(month.getRange()).isEqualTo("MONTH");
        assertThat(month.getWeeklyBreakdown()).isNotEmpty();

        AttendanceHistoryData year = trackingService.fetchAttendanceHistory(member.getId(), AttendanceHistoryRange.YEAR);
        assertThat(year.getRange()).isEqualTo("YEAR");
        assertThat(year.getMonthlyBreakdown()).hasSize(12);
    }
}
