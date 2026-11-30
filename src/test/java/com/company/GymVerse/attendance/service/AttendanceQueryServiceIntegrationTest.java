package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.LiveAttendanceSummary;
import com.company.GymVerse.attendance.dto.LiveRosterEntry;
import com.company.GymVerse.attendance.dto.MemberAttendanceSnapshot;
import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.models.central.enums.TenantRole;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MemberMembership;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.models.tenant.PlanTier;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.models.tenant.enums.PaymentStatus;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.multitanancy.TenantDataSourceCache;
import com.company.GymVerse.multitanancy.TenantDatabaseService;
import com.company.GymVerse.multitanancy.TenantFlywayService;
import com.company.GymVerse.multitanancy.TenantRoutingBridge;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.GymConfigRepository;
import com.company.GymVerse.repositories.tenant.MemberMembershipRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import com.company.GymVerse.repositories.tenant.MembershipPlanRepository;
import com.company.GymVerse.repositories.tenant.PlanTierRepository;
import com.company.GymVerse.repositories.tenant.TenantUserRepository;
import com.company.GymVerse.tenantAdmin.request.TenantAdminRequest;
import com.company.GymVerse.tenantAdmin.request.enums.TenantAdminRequestType;
import com.company.GymVerse.tenantAdmin.request.liveRoster.FetchLiveRosterRequest;
import com.company.GymVerse.tenantAdmin.response.TenantAdminResponse;
import com.company.GymVerse.tenantAdmin.service.dashboard.FetchAdminDashboardService;
import com.company.GymVerse.tenantAdmin.service.liveRoster.FetchLiveRosterService;
import com.company.GymVerse.tenantAdmin.service.members.FetchMemberDetailsService;
import com.company.GymVerse.tenantAdmin.request.members.FetchMemberDetailsRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Story 6.1: Reusable Attendance Engine & Live Port MySQL Integration Test")
class AttendanceQueryServiceIntegrationTest {

    private static final String TENANT_DB = "gym_db_attendance_test_001";
    private static final double GYM_LAT = 19.0760;
    private static final double GYM_LNG = 72.8777;

    @Autowired
    private TenantDatabaseService tenantDatabaseService;

    @Autowired
    private TenantFlywayService tenantFlywayService;

    @Autowired
    private TenantDataSourceCache tenantDataSourceCache;

    @Autowired
    private TenantRoutingBridge routingBridge;

    @Autowired
    private GymConfigRepository gymConfigRepository;

    @Autowired
    private TenantUserRepository tenantUserRepository;

    @Autowired
    private PlanTierRepository planTierRepository;

    @Autowired
    private MembershipPlanRepository membershipPlanRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MemberMembershipRepository memberMembershipRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private AttendanceTrackingService attendanceTrackingService;

    @Autowired
    private AttendanceQueryPort attendanceQueryPort;

    @Autowired
    private FetchAdminDashboardService fetchAdminDashboardService;

    @Autowired
    private FetchLiveRosterService fetchLiveRosterService;

    @Autowired
    private FetchMemberDetailsService fetchMemberDetailsService;

    @BeforeEach
    void setUp() {
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
        tenantDatabaseService.createDatabase(TENANT_DB);
        tenantFlywayService.migrate(TENANT_DB);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("9001", null, List.of(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN")))
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
    }

    @Test
    @DisplayName("Persists check-in/check-out and powers AttendanceQueryPort + Phase 5 Admin live metrics against MySQL")
    void liveAttendancePowersQueryPortAndTenantAdmin() {
        routingBridge.runInTenant(TENANT_DB, () -> {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);

            gymConfigRepository.saveAndFlush(GymConfig.builder()
                    .latitude(GYM_LAT)
                    .longitude(GYM_LNG)
                    .radius(200.0)
                    .timeZone("UTC")
                    .openingTime(LocalTime.of(5, 0))
                    .closingTime(LocalTime.of(23, 0))
                    .build());

            PlanTier elite = planTierRepository.findByNameIgnoreCase("ELITE").orElseThrow();
            MembershipPlan elitePlan = membershipPlanRepository.saveAndFlush(MembershipPlan.builder()
                    .name("Elite Monthly").planTier(elite)
                    .basePrice(new BigDecimal("100.00")).finalPrice(new BigDecimal("100.00"))
                    .durationDays(30).active(true).build());

            // Member 1: Active expiring in 3 days + checked in yesterday + checking in today
            TenantUser u1 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(7101L).firstName("Alice").lastName("Ray")
                    .email("alice@gym.com").phoneNumber("555-0101").role(TenantRole.MEMBER).active(true).build());
            Member m1 = memberRepository.saveAndFlush(Member.builder()
                    .user(u1).joinDate(today.minusDays(27)).gymId("MEM-A01").type(MemberType.REGULAR).build());
            memberMembershipRepository.saveAndFlush(MemberMembership.builder()
                    .member(m1).plan(elitePlan).priceAtPurchase(new BigDecimal("100.00"))
                    .finalPrice(new BigDecimal("100.00")).paidAmount(new BigDecimal("100.00"))
                    .paymentStatus(PaymentStatus.PAID).startDate(today.minusDays(27)).endDate(today.plusDays(3))
                    .active(true).build());

            Instant yesterdayIn = Instant.now().minus(1, ChronoUnit.DAYS);
            attendanceRepository.saveAndFlush(Attendance.builder()
                    .member(m1)
                    .date(today.minusDays(1))
                    .checkInTime(yesterdayIn)
                    .checkOutTime(yesterdayIn.plus(60, ChronoUnit.MINUTES))
                    .status(AttendanceStatus.CHECKED_OUT)
                    .autoCheckedOut(false)
                    .build());

            // Member 2: Trial member checked in live
            TenantUser u2 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(7102L).firstName("Bob").lastName("Stone")
                    .email("bob@gym.com").phoneNumber("555-0102").role(TenantRole.MEMBER).active(true).build());
            Member m2 = memberRepository.saveAndFlush(Member.builder()
                    .user(u2).joinDate(today.minusDays(1)).gymId("MEM-A02")
                    .type(MemberType.TRIAL).trialEndDate(today.plusDays(5)).build());

            // Member 3: Expired member checked in live, then auto checked out
            TenantUser u3 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(7103L).firstName("Charlie").lastName("Zero")
                    .email("charlie@gym.com").phoneNumber("555-0103").role(TenantRole.MEMBER).active(true).build());
            Member m3 = memberRepository.saveAndFlush(Member.builder()
                    .user(u3).joinDate(today.minusDays(40)).gymId("MEM-A03").type(MemberType.REGULAR).build());
            memberMembershipRepository.saveAndFlush(MemberMembership.builder()
                    .member(m3).plan(elitePlan).priceAtPurchase(new BigDecimal("100.00"))
                    .finalPrice(new BigDecimal("100.00")).paidAmount(new BigDecimal("100.00"))
                    .paymentStatus(PaymentStatus.PAID).startDate(today.minusDays(40)).endDate(today.minusDays(10))
                    .active(true).build());

            attendanceTrackingService.checkIn(m1, GYM_LAT, GYM_LNG);
            attendanceTrackingService.checkIn(m2, GYM_LAT, GYM_LNG);
            attendanceTrackingService.checkIn(m3, GYM_LAT, GYM_LNG);

            // Live port assertions
            LiveAttendanceSummary summary = attendanceQueryPort.getLiveAttendanceSummary(today.plusDays(7));
            assertThat(summary.getLiveMembersCount()).isEqualTo(3L);
            assertThat(summary.getLiveExpiringSoonCount()).isEqualTo(1L);
            assertThat(summary.getLiveTrialCount()).isEqualTo(1L);
            assertThat(summary.getLiveExpiredCount()).isEqualTo(1L);

            assertThat(attendanceQueryPort.getLiveMemberIds()).containsExactlyInAnyOrder(m1.getId(), m2.getId(), m3.getId());

            MemberAttendanceSnapshot m1Snapshot = attendanceQueryPort.getMemberAttendanceSnapshot(m1.getId());
            assertThat(m1Snapshot.getTotalVisitCount()).isEqualTo(2L);
            assertThat(m1Snapshot.getCurrentStreak()).isEqualTo(2);
            assertThat(m1Snapshot.isCheckedInToday()).isTrue();
            assertThat(m1Snapshot.getCheckInTime()).isNotNull();

            Page<LiveRosterEntry> trialRoster = attendanceQueryPort.getLiveRoster(
                    "Bob", "TRIAL", PageRequest.of(0, 10, Sort.by("memberName"))
            );
            assertThat(trialRoster.getTotalElements()).isEqualTo(1L);
            assertThat(trialRoster.getContent().get(0).getGymId()).isEqualTo("MEM-A02");

            // Phase 5 TenantAdmin endpoints automatically light up via AttendanceQueryServiceImpl
            TenantAdminResponse dashRes = fetchAdminDashboardService.execute(TenantAdminRequest.builder()
                    .tenantAdminRequestType(TenantAdminRequestType.FETCH_ADMIN_DASHBOARD)
                    .build());
            assertThat(dashRes.getAdminDashboardResponse().getLiveMembers()).isEqualTo(3L);
            assertThat(dashRes.getAdminDashboardResponse().getMembershipExpiryCard().getLiveExpiringSoonCount()).isEqualTo(1L);

            TenantAdminResponse rosterRes = fetchLiveRosterService.execute(TenantAdminRequest.builder()
                    .tenantAdminRequestType(TenantAdminRequestType.FETCH_LIVE_ROSTER)
                    .fetchLiveRosterRequest(FetchLiveRosterRequest.builder().membershipFilter("EXPIRED").build())
                    .build());
            assertThat(rosterRes.getLiveRosterResponse().getTotalLiveCount()).isEqualTo(3L);
            assertThat(rosterRes.getLiveRosterResponse().getRoster().totalElements()).isEqualTo(1L);

            TenantAdminResponse detailsRes = fetchMemberDetailsService.execute(TenantAdminRequest.builder()
                    .tenantAdminRequestType(TenantAdminRequestType.FETCH_MEMBER_DETAILS)
                    .fetchMemberDetailsRequest(FetchMemberDetailsRequest.builder().memberId(m1.getId()).build())
                    .build());
            assertThat(detailsRes.getMemberDetailsResponse().getAttendanceActivity().getTotalVisitCount()).isEqualTo(2L);
            assertThat(detailsRes.getMemberDetailsResponse().getAttendanceActivity().getCurrentStreak()).isEqualTo(2);
            assertThat(detailsRes.getMemberDetailsResponse().getAttendanceActivity().getDailyAttendance().isCheckedIn()).isTrue();

            // Auto check-out m3 -> live count drops to 2, while batched checked-in-today still includes all 3 members who visited today
            attendanceTrackingService.autoCheckOut(m3, GYM_LAT + 0.05, GYM_LNG);
            assertThat(attendanceQueryPort.getLiveMemberIds()).containsExactlyInAnyOrder(m1.getId(), m2.getId());
            assertThat(attendanceQueryPort.getCheckedInTodayMemberIds(List.of(m1.getId(), m2.getId(), m3.getId())))
                    .containsExactlyInAnyOrder(m1.getId(), m2.getId(), m3.getId());
            assertThat(attendanceTrackingService.fetchAttendanceHistory(m1.getId(), AttendanceHistoryRange.WEEK).getPresent())
                    .isGreaterThanOrEqualTo(1L);
        });
    }
}
