package com.company.GymVerse.member.service.membership;

import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ConflictException;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapperImpl;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.request.membership.RequestMembershipRequest;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidationsImpl;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MemberMembership;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.models.tenant.MembershipRequest;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.models.tenant.enums.MembershipRequestStatus;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.repositories.tenant.MemberMembershipRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import com.company.GymVerse.repositories.tenant.MembershipPlanRepository;
import com.company.GymVerse.repositories.tenant.MembershipRequestRepository;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Story 6.6: Member Membership Services Unit Tests")
class MemberMembershipServiceTest {

    private Member member;
    private List<MemberMembership> memberships;
    private List<MembershipRequest> membershipRequests;
    private Map<Long, MembershipPlan> plans;
    private AtomicLong reqSeq;

    private FetchCurrentMembershipService fetchCurrentMembershipService;
    private RequestMembershipService requestMembershipService;

    @BeforeEach
    void setUp() {
        TenantUser user = TenantUser.builder().id(10L).centralUserId(501L).email("m@gym.com").build();
        member = Member.builder()
                .id(100L)
                .user(user)
                .joinDate(LocalDate.now(ZoneOffset.UTC).minusDays(2))
                .type(MemberType.REGULAR)
                .build();

        memberships = new ArrayList<>();
        membershipRequests = new ArrayList<>();
        reqSeq = new AtomicLong(1L);

        MembershipPlan activePlan = MembershipPlan.builder()
                .id(1L).name("Elite Monthly").durationDays(30)
                .basePrice(new BigDecimal("100.00")).finalPrice(new BigDecimal("100.00"))
                .active(true).trial(false).build();
        MembershipPlan inactivePlan = MembershipPlan.builder()
                .id(2L).name("Archived Plan").durationDays(30)
                .basePrice(new BigDecimal("80.00")).finalPrice(new BigDecimal("80.00"))
                .active(false).trial(false).build();
        MembershipPlan trialPlan = MembershipPlan.builder()
                .id(3L).name("Free Trial").durationDays(3)
                .basePrice(BigDecimal.ZERO).finalPrice(BigDecimal.ZERO)
                .active(true).trial(true).build();
        plans = Map.of(1L, activePlan, 2L, inactivePlan, 3L, trialPlan);

        TenantUserRepository userRepo = (TenantUserRepository) Proxy.newProxyInstance(
                TenantUserRepository.class.getClassLoader(),
                new Class<?>[]{TenantUserRepository.class},
                (p, m, args) -> "findByCentralUserId".equals(m.getName()) ? Optional.of(user) : Optional.empty()
        );
        MemberRepository memberRepo = (MemberRepository) Proxy.newProxyInstance(
                MemberRepository.class.getClassLoader(),
                new Class<?>[]{MemberRepository.class},
                (p, m, args) -> "findByUserId".equals(m.getName()) ? Optional.of(member) : Optional.empty()
        );
        MemberMembershipRepository mmRepo = (MemberMembershipRepository) Proxy.newProxyInstance(
                MemberMembershipRepository.class.getClassLoader(),
                new Class<?>[]{MemberMembershipRepository.class},
                (p, m, args) -> "findAllWithPlanByMemberIdIn".equals(m.getName()) ? memberships : List.of()
        );
        MembershipPlanRepository planRepo = (MembershipPlanRepository) Proxy.newProxyInstance(
                MembershipPlanRepository.class.getClassLoader(),
                new Class<?>[]{MembershipPlanRepository.class},
                (p, m, args) -> "findById".equals(m.getName()) ? Optional.ofNullable(plans.get((Long) args[0])) : Optional.empty()
        );
        MembershipRequestRepository mrRepo = (MembershipRequestRepository) Proxy.newProxyInstance(
                MembershipRequestRepository.class.getClassLoader(),
                new Class<?>[]{MembershipRequestRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "findByUserIdAndPlanIdAndStatus" -> membershipRequests.stream()
                            .filter(r -> r.getUser().getId().equals(args[0])
                                    && r.getPlan().getId().equals(args[1])
                                    && r.getStatus() == args[2])
                            .findFirst();
                    case "save" -> {
                        MembershipRequest mr = (MembershipRequest) args[0];
                        if (mr.getId() == null) {
                            mr.setId(reqSeq.getAndIncrement());
                            membershipRequests.add(mr);
                        }
                        yield mr;
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        AttendanceGeofenceValidations geofenceValidations = new AttendanceGeofenceValidations() {
            @Override public GymConfig validateInsideGym(Double lat, Double lng, String msg) { return null; }
            @Override public GymConfig validateOutsideGym(Double lat, Double lng, String msg) { return null; }
            @Override public void validateNoActiveSession(Long memberId) {}
            @Override public Attendance validateActiveSession(Long memberId) { return null; }
            @Override public ZoneId resolveGymZoneId() { return ZoneOffset.UTC; }
            @Override public ZoneId resolveZoneId(GymConfig gymConfig) { return ZoneOffset.UTC; }
        };

        MemberContextHelper contextHelper = new MemberContextHelper(new JwtUtil(), new MockHttpServletRequest(), userRepo, memberRepo);
        MemberValidationsImpl validations = new MemberValidationsImpl();
        MemberMapperImpl mapper = new MemberMapperImpl();

        fetchCurrentMembershipService = new FetchCurrentMembershipService(mmRepo, geofenceValidations, contextHelper, validations, mapper);
        requestMembershipService = new RequestMembershipService(planRepo, mrRepo, contextHelper, validations, mapper);

        TenantContext.setCurrentTenant("gym_db_test");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("501", null, List.of(new SimpleGrantedAuthority("ROLE_MEMBER")))
        );
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("FETCH_CURRENT_MEMBERSHIP fetches DB TRIAL/PAID/expired plans and returns No active plan when empty")
    void fetchCurrentMembership_AllStates() {
        // No membership -> 200 "No active plan"
        MemberResponse noneRes = fetchCurrentMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.FETCH_CURRENT_MEMBERSHIP).build());
        assertThat(noneRes.getMessage()).isEqualTo("No active plan");
        assertThat(noneRes.getCurrentMembershipResponse().getType()).isEqualTo("NONE");
        assertThat(noneRes.getCurrentMembershipResponse().getTitle()).isEqualTo("No active plan");
        assertThat(noneRes.getCurrentMembershipResponse().getDaysLeft()).isZero();
        assertThat(noneRes.getCurrentMembershipResponse().getTotalDays()).isZero();
        assertThat(noneRes.getCurrentMembershipResponse().getExpired()).isTrue();

        // Active DB TRIAL plan (also with MemberType.TRIAL set on Member)
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        member.setType(MemberType.TRIAL);
        member.setTrialEndDate(today.plusDays(3));
        memberships.add(MemberMembership.builder()
                .id(1L).member(member).plan(plans.get(3L))
                .startDate(today).endDate(today.plusDays(3))
                .active(true).trial(true).build());
        MemberResponse trialRes = fetchCurrentMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.FETCH_CURRENT_MEMBERSHIP).build());
        assertThat(trialRes.getCurrentMembershipResponse().getType()).isEqualTo("TRIAL");
        assertThat(trialRes.getCurrentMembershipResponse().getTitle()).isEqualTo("Free Trial");
        assertThat(trialRes.getCurrentMembershipResponse().getDaysLeft()).isEqualTo(3L);
        assertThat(trialRes.getCurrentMembershipResponse().getTotalDays()).isEqualTo(3L);
        assertThat(trialRes.getCurrentMembershipResponse().getExpired()).isFalse();

        // Active PAID membership
        memberships.clear();
        member.setType(MemberType.REGULAR);
        member.setTrialEndDate(null);
        memberships.add(MemberMembership.builder()
                .id(2L).member(member).plan(plans.get(1L))
                .startDate(today.minusDays(10)).endDate(today.plusDays(20))
                .active(true).trial(false).build());

        MemberResponse paidRes = fetchCurrentMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.FETCH_CURRENT_MEMBERSHIP).build());
        assertThat(paidRes.getCurrentMembershipResponse().getType()).isEqualTo("PAID");
        assertThat(paidRes.getCurrentMembershipResponse().getTitle()).isEqualTo("Elite Monthly");
        assertThat(paidRes.getCurrentMembershipResponse().getDaysLeft()).isEqualTo(20L);
        assertThat(paidRes.getCurrentMembershipResponse().getTotalDays()).isEqualTo(30L);
        assertThat(paidRes.getCurrentMembershipResponse().getExpired()).isFalse();

        // Expired membership
        memberships.clear();
        memberships.add(MemberMembership.builder()
                .id(3L).member(member).plan(plans.get(1L))
                .startDate(today.minusDays(40)).endDate(today.minusDays(10))
                .active(false).trial(false).build());
        MemberResponse expiredRes = fetchCurrentMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.FETCH_CURRENT_MEMBERSHIP).build());
        assertThat(expiredRes.getCurrentMembershipResponse().getType()).isEqualTo("PAID");
        assertThat(expiredRes.getCurrentMembershipResponse().getTitle()).isEqualTo("Elite Monthly");
        assertThat(expiredRes.getCurrentMembershipResponse().getDaysLeft()).isZero();
        assertThat(expiredRes.getCurrentMembershipResponse().getExpired()).isTrue();
    }

    @Test
    @DisplayName("REQUEST_MEMBERSHIP saves PENDING request and enforces active plan and duplicate guards")
    void requestMembership_SuccessAndGuards() {
        // Inactive plan -> 400
        assertThatThrownBy(() -> requestMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.REQUEST_MEMBERSHIP)
                .requestMembershipRequest(RequestMembershipRequest.builder().planId(2L).build())
                .build()))
                .isInstanceOf(BadRequestException.class);

        // Trial plan -> 400 (trials are admin-assigned on join approval, not member-requested)
        assertThatThrownBy(() -> requestMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.REQUEST_MEMBERSHIP)
                .requestMembershipRequest(RequestMembershipRequest.builder().planId(3L).build())
                .build()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Trial membership plans cannot be requested directly");

        // Unknown plan -> 404
        assertThatThrownBy(() -> requestMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.REQUEST_MEMBERSHIP)
                .requestMembershipRequest(RequestMembershipRequest.builder().planId(999L).build())
                .build()))
                .isInstanceOf(ResourceNotFoundException.class);

        // Valid request -> 200
        MemberResponse res = requestMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.REQUEST_MEMBERSHIP)
                .requestMembershipRequest(RequestMembershipRequest.builder().planId(1L).note("Upgrade next month").build())
                .build());
        assertThat(res.getMessage()).isEqualTo("Membership request submitted successfully");
        assertThat(membershipRequests).hasSize(1);
        assertThat(membershipRequests.get(0).getStatus()).isEqualTo(MembershipRequestStatus.PENDING);

        // Duplicate PENDING -> 409
        assertThatThrownBy(() -> requestMembershipService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.REQUEST_MEMBERSHIP)
                .requestMembershipRequest(RequestMembershipRequest.builder().planId(1L).build())
                .build()))
                .isInstanceOf(ConflictException.class);
    }
}
