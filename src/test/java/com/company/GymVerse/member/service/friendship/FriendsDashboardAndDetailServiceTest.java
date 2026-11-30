package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.attendance.dto.MemberAttendanceSnapshot;
import com.company.GymVerse.attendance.service.AttendanceQueryPort;
import com.company.GymVerse.attendance.service.AttendanceQueryStubImpl;
import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.member.helper.FriendStreakService;
import com.company.GymVerse.member.helper.FriendStreakStats;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapperImpl;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.request.friendship.FriendTargetRequest;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidationsImpl;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.FriendRequest;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.FriendRequestStatus;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendRequestRepository;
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
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Story 6.5: Friends Dashboard & Detail Services Unit Tests")
class FriendsDashboardAndDetailServiceTest {

    private Member alice;
    private Member bob;
    private Member carol;

    private FetchFriendRequestsService fetchFriendRequestsService;
    private FriendsDashboardService friendsDashboardService;
    private FriendGymTogetherDetailService friendDetailService;

    @BeforeEach
    void setUp() {
        TenantUser u1 = TenantUser.builder().id(10L).centralUserId(501L).firstName("Alice").lastName("Ray").build();
        TenantUser u2 = TenantUser.builder().id(11L).centralUserId(502L).firstName("Bob").lastName("Stone").build();
        TenantUser u3 = TenantUser.builder().id(12L).centralUserId(503L).firstName("Carol").lastName("Vance").build();

        alice = Member.builder().id(100L).user(u1).gymId("MEM-100").build();
        bob = Member.builder().id(101L).user(u2).gymId("MEM-101").build();
        carol = Member.builder().id(102L).user(u3).gymId("MEM-102").build();

        Map<Long, Member> membersById = Map.of(100L, alice, 101L, bob, 102L, carol);
        CustomFriend aliceToBob = CustomFriend.builder()
                .id(1L)
                .userMember(alice)
                .friendMember(bob)
                .customName("Gym Buddy")
                .createdAt(Instant.now().minus(14, ChronoUnit.DAYS))
                .build();

        List<FriendRequest> pendingReceived = List.of(
                FriendRequest.builder().id(10L).senderMember(carol).receiverMember(alice).status(FriendRequestStatus.PENDING).build()
        );
        List<FriendRequest> pendingSent = List.of();

        TenantUserRepository userRepo = (TenantUserRepository) Proxy.newProxyInstance(
                TenantUserRepository.class.getClassLoader(),
                new Class<?>[]{TenantUserRepository.class},
                (p, m, args) -> "findByCentralUserId".equals(m.getName()) ? Optional.of(u1) : Optional.empty()
        );

        MemberRepository memberRepo = (MemberRepository) Proxy.newProxyInstance(
                MemberRepository.class.getClassLoader(),
                new Class<?>[]{MemberRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "findByUserId" -> Optional.of(alice);
                    case "findById" -> Optional.ofNullable(membersById.get((Long) args[0]));
                    case "findByIdIn" -> {
                        @SuppressWarnings("unchecked")
                        Collection<Long> ids = (Collection<Long>) args[0];
                        yield ids.stream().map(membersById::get).toList();
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        CustomFriendRepository cfRepo = (CustomFriendRepository) Proxy.newProxyInstance(
                CustomFriendRepository.class.getClassLoader(),
                new Class<?>[]{CustomFriendRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "findByUserMemberId" -> List.of(aliceToBob);
                    case "findByUserMemberIdAndFriendMemberId" ->
                            Long.valueOf(101L).equals(args[1]) ? Optional.of(aliceToBob) : Optional.empty();
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        FriendRequestRepository frRepo = (FriendRequestRepository) Proxy.newProxyInstance(
                FriendRequestRepository.class.getClassLoader(),
                new Class<?>[]{FriendRequestRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "findByReceiverMemberIdAndStatus" -> pendingReceived;
                    case "findBySenderMemberIdAndStatus" -> pendingSent;
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        AttendanceQueryPort attendanceQueryPort = new AttendanceQueryStubImpl() {
            @Override
            public List<Long> getLiveMemberIds() {
                return List.of(101L);
            }

            @Override
            public MemberAttendanceSnapshot getMemberAttendanceSnapshot(final Long memberId) {
                return MemberAttendanceSnapshot.builder().checkedInToday(Long.valueOf(101L).equals(memberId)).build();
            }
        };

        AttendanceGeofenceValidations geofenceValidations = new AttendanceGeofenceValidations() {
            @Override
            public GymConfig validateInsideGym(Double lat, Double lng, String msg) { return null; }
            @Override
            public GymConfig validateOutsideGym(Double lat, Double lng, String msg) { return null; }
            @Override
            public void validateNoActiveSession(Long memberId) {}
            @Override
            public Attendance validateActiveSession(Long memberId) { return null; }
            @Override
            public ZoneId resolveGymZoneId() { return ZoneOffset.UTC; }
            @Override
            public ZoneId resolveZoneId(GymConfig gymConfig) { return ZoneOffset.UTC; }
        };

        FriendStreakService streakService = new FriendStreakService(null, null, null, null) {
            @Override
            public FriendStreakStats getStats(final Long memberIdA, final Long memberIdB) {
                return new FriendStreakStats(3, 5, 4, 2, LocalDate.now());
            }
        };

        MemberContextHelper contextHelper = new MemberContextHelper(new JwtUtil(), new MockHttpServletRequest(), userRepo, memberRepo);
        MemberValidationsImpl validations = new MemberValidationsImpl();
        MemberMapperImpl mapper = new MemberMapperImpl();

        fetchFriendRequestsService = new FetchFriendRequestsService(frRepo, memberRepo, contextHelper, validations, mapper);
        friendsDashboardService = new FriendsDashboardService(
                frRepo, memberRepo, cfRepo, attendanceQueryPort, streakService, contextHelper, validations, mapper
        );
        friendDetailService = new FriendGymTogetherDetailService(
                memberRepo, cfRepo, attendanceQueryPort, geofenceValidations, streakService, contextHelper, validations, mapper
        );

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
    @DisplayName("GET_FRIEND_REQUESTS, GET_MY_FRIENDS, and GET_FRIEND_DETAIL return live status, custom names, and streaks")
    void requestsDashboardAndDetail() {
        MemberResponse reqRes = fetchFriendRequestsService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.GET_FRIEND_REQUESTS).build());
        assertThat(reqRes.getFriendRequestsResponse().getReceivedRequestsList()).hasSize(1);
        assertThat(reqRes.getFriendRequestsResponse().getReceivedRequestsList().get(0).getName()).isEqualTo("Carol Vance");
        assertThat(reqRes.getFriendRequestsResponse().getSentRequestsList()).isEmpty();

        MemberResponse dashRes = friendsDashboardService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.GET_MY_FRIENDS).build());
        assertThat(dashRes.getFriendsDashboardResponse().getTotalFriends()).isEqualTo(1L);
        assertThat(dashRes.getFriendsDashboardResponse().getReceivedRequests()).isEqualTo(1L);
        assertThat(dashRes.getFriendsDashboardResponse().getSentRequests()).isZero();
        assertThat(dashRes.getFriendsDashboardResponse().getFriends().get(0).getName()).isEqualTo("Gym Buddy");
        assertThat(dashRes.getFriendsDashboardResponse().getFriends().get(0).isInGymNow()).isTrue();
        assertThat(dashRes.getFriendsDashboardResponse().getFriends().get(0).getCurrentStreak()).isEqualTo(3);

        MemberResponse detailRes = friendDetailService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.GET_FRIEND_DETAIL)
                .friendDetailRequest(FriendTargetRequest.builder().friendMemberId(101L).build())
                .build());
        assertThat(detailRes.getFriendDetailResponse().getName()).isEqualTo("Bob Stone");
        assertThat(detailRes.getFriendDetailResponse().getCustomName()).isEqualTo("Gym Buddy");
        assertThat(detailRes.getFriendDetailResponse().isInGymNow()).isTrue();
        assertThat(detailRes.getFriendDetailResponse().getTogetherCheckIns()).isEqualTo(4);
        assertThat(detailRes.getFriendDetailResponse().getTogetherCheckOuts()).isEqualTo(2);
        assertThat(detailRes.getFriendDetailResponse().getAvgPerWeek()).isEqualTo(2.0);

        // Non-friend rejected
        assertThatThrownBy(() -> friendDetailService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.GET_FRIEND_DETAIL)
                .friendDetailRequest(FriendTargetRequest.builder().friendMemberId(102L).build())
                .build()))
                .isInstanceOf(BadRequestException.class);
    }
}
