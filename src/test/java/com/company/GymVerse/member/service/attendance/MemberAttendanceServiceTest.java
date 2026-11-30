package com.company.GymVerse.member.service.attendance;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.attendance.service.AttendanceTrackingService;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.member.helper.FriendStreakHook;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapperImpl;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.attendance.FetchAttendanceHistoryRequest;
import com.company.GymVerse.member.request.attendance.GeoCoordinatesRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidationsImpl;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import com.company.GymVerse.repositories.tenant.TenantUserRepository;
import com.company.GymVerse.security.jwt.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Story 6.3: Member Attendance Gateway Unit Tests")
class MemberAttendanceServiceTest {

    private List<String> streakEvents;
    private MemberCheckInService checkInService;
    private MemberCheckOutService checkOutService;
    private MemberAutoCheckOutService autoCheckOutService;
    private MemberFetchAttendanceHistoryService historyService;

    @BeforeEach
    void setUp() {
        streakEvents = new ArrayList<>();
        TenantUser localUser = TenantUser.builder().id(10L).centralUserId(5001L).email("m@gym.com").build();
        Member member = Member.builder().id(20L).user(localUser).gymId("MEM-20").build();

        TenantUserRepository userRepo = (TenantUserRepository) Proxy.newProxyInstance(
                TenantUserRepository.class.getClassLoader(),
                new Class<?>[]{TenantUserRepository.class},
                (p, m, args) -> "findByCentralUserId".equals(m.getName()) ? Optional.of(localUser) : Optional.empty()
        );
        MemberRepository memberRepo = (MemberRepository) Proxy.newProxyInstance(
                MemberRepository.class.getClassLoader(),
                new Class<?>[]{MemberRepository.class},
                (p, m, args) -> "findByUserId".equals(m.getName()) ? Optional.of(member) : Optional.empty()
        );

        MemberContextHelper contextHelper = new MemberContextHelper(
                new JwtUtil(), new MockHttpServletRequest(), userRepo, memberRepo
        );
        MemberValidationsImpl validations = new MemberValidationsImpl();
        MemberMapperImpl mapper = new MemberMapperImpl();

        FriendStreakHook hook = new FriendStreakHook() {
            @Override
            public void onMemberCheckIn(final Long memberId, final LocalDate date) {
                streakEvents.add("IN:" + memberId + ":" + date);
            }

            @Override
            public void onMemberCheckOut(final Long memberId, final LocalDate date) {
                streakEvents.add("OUT:" + memberId + ":" + date);
            }
        };

        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        AttendanceTrackingService trackingService = new AttendanceTrackingService() {
            @Override
            public CheckInResult checkIn(final Member m, final Double lat, final Double lng) {
                return CheckInResult.builder().attendanceId(1L).memberId(m.getId()).date(today).checkInTime(now).build();
            }

            @Override
            public CheckOutResult checkOut(final Member m, final Double lat, final Double lng) {
                return CheckOutResult.builder().attendanceId(1L).memberId(m.getId()).date(today).checkOutTime(now).autoCheckedOut(false).build();
            }

            @Override
            public CheckOutResult autoCheckOut(final Member m, final Double lat, final Double lng) {
                return CheckOutResult.builder().attendanceId(1L).memberId(m.getId()).date(today).checkOutTime(now).autoCheckedOut(true).build();
            }

            @Override
            public AttendanceHistoryData fetchAttendanceHistory(final Long memberId, final AttendanceHistoryRange range) {
                return AttendanceHistoryData.builder().range(range.name()).present(3L).percentage(43).build();
            }
        };

        checkInService = new MemberCheckInService(trackingService, hook, contextHelper, validations, mapper);
        checkOutService = new MemberCheckOutService(trackingService, hook, contextHelper, validations, mapper);
        autoCheckOutService = new MemberAutoCheckOutService(trackingService, hook, contextHelper, validations, mapper);
        historyService = new MemberFetchAttendanceHistoryService(trackingService, contextHelper, validations, mapper);

        TenantContext.setCurrentTenant("gym_db_test");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("5001", null, List.of(new SimpleGrantedAuthority("ROLE_MEMBER")))
        );
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Delegates CHECK_IN, CHECK_OUT, AUTO_CHECK_OUT to /attendance and triggers FriendStreakHook")
    void checkInAndCheckOut_DelegateAndTriggerStreakHooks() {
        MemberResponse inRes = checkInService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.CHECK_IN)
                .checkInRequest(GeoCoordinatesRequest.builder().latitude(19.0).longitude(72.0).build())
                .build());
        assertThat(inRes.getMessage()).isEqualTo("Checked in successfully");
        assertThat(inRes.getCheckInResponse().getCheckInTime()).isNotNull();

        MemberResponse outRes = checkOutService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.CHECK_OUT)
                .checkOutRequest(GeoCoordinatesRequest.builder().latitude(19.0).longitude(72.0).build())
                .build());
        assertThat(outRes.getMessage()).isEqualTo("Checked out successfully");
        assertThat(outRes.getCheckOutResponse().getAutoCheckedOut()).isFalse();

        MemberResponse autoRes = autoCheckOutService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.AUTO_CHECK_OUT)
                .autoCheckOutRequest(GeoCoordinatesRequest.builder().latitude(20.0).longitude(73.0).build())
                .build());
        assertThat(autoRes.getMessage()).isEqualTo("Auto checked out successfully");
        assertThat(autoRes.getCheckOutResponse().getAutoCheckedOut()).isTrue();

        assertThat(streakEvents).hasSize(3);
        assertThat(streakEvents.get(0)).startsWith("IN:20:");
        assertThat(streakEvents.get(1)).startsWith("OUT:20:");
        assertThat(streakEvents.get(2)).startsWith("OUT:20:");
    }

    @Test
    @DisplayName("Delegates FETCH_ATTENDANCE_HISTORY and rejects missing coordinates/range payloads")
    void fetchHistoryAndValidationGuards() {
        MemberResponse histRes = historyService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.FETCH_ATTENDANCE_HISTORY)
                .fetchAttendanceHistoryRequest(FetchAttendanceHistoryRequest.builder()
                        .attendanceRange(AttendanceHistoryRange.WEEK).build())
                .build());
        assertThat(histRes.getAttendanceHistoryResponse().getRange()).isEqualTo("WEEK");
        assertThat(histRes.getAttendanceHistoryResponse().getPresent()).isEqualTo(3L);

        assertThatThrownBy(() -> checkInService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.CHECK_IN)
                .build()))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> historyService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.FETCH_ATTENDANCE_HISTORY)
                .build()))
                .isInstanceOf(BadRequestException.class);
    }
}
