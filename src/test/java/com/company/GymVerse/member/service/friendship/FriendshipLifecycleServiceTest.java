package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ConflictException;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapperImpl;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.request.friendship.CustomFriendNameRequest;
import com.company.GymVerse.member.request.friendship.FriendTargetRequest;
import com.company.GymVerse.member.request.friendship.SearchMemberRequest;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidationsImpl;
import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.FriendRequest;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Story 6.4: Friendship Lifecycle Unit Tests")
class FriendshipLifecycleServiceTest {

    private Member alice;
    private Member bob;
    private TenantUser aliceUser;
    private TenantUser bobUser;
    private List<FriendRequest> requests;
    private List<CustomFriend> friendships;
    private AtomicLong reqSeq;
    private AtomicLong cfSeq;
    private Long currentCentralUserId;

    private SearchMemberService searchMemberService;
    private SendFriendRequestService sendFriendRequestService;
    private AcceptFriendRequestService acceptFriendRequestService;
    private RejectFriendRequestService rejectFriendRequestService;
    private RemovedFriendService removedFriendService;
    private UpdateCustomFriendNameService updateCustomFriendNameService;

    @BeforeEach
    void setUp() {
        requests = new ArrayList<>();
        friendships = new ArrayList<>();
        reqSeq = new AtomicLong(1L);
        cfSeq = new AtomicLong(1L);

        aliceUser = TenantUser.builder().id(10L).centralUserId(501L).firstName("Alice").lastName("Ray").email("alice@gym.com").build();
        bobUser = TenantUser.builder().id(11L).centralUserId(502L).firstName("Bob").lastName("Stone").email("bob@gym.com").build();
        alice = Member.builder().id(100L).user(aliceUser).gymId("MEM-100").build();
        bob = Member.builder().id(101L).user(bobUser).gymId("MEM-101").build();

        Map<Long, TenantUser> usersByCentral = Map.of(501L, aliceUser, 502L, bobUser);
        Map<Long, Member> membersByUserId = Map.of(10L, alice, 11L, bob);
        Map<Long, Member> membersById = Map.of(100L, alice, 101L, bob);

        TenantUserRepository userRepo = (TenantUserRepository) Proxy.newProxyInstance(
                TenantUserRepository.class.getClassLoader(),
                new Class<?>[]{TenantUserRepository.class},
                (p, m, args) -> "findByCentralUserId".equals(m.getName())
                        ? Optional.ofNullable(usersByCentral.get((Long) args[0]))
                        : Optional.empty()
        );

        MemberRepository memberRepo = (MemberRepository) Proxy.newProxyInstance(
                MemberRepository.class.getClassLoader(),
                new Class<?>[]{MemberRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "findByUserId" -> Optional.ofNullable(membersByUserId.get((Long) args[0]));
                    case "findById" -> Optional.ofNullable(membersById.get((Long) args[0]));
                    case "findByGymId" -> membersById.values().stream()
                            .filter(mem -> args[0].equals(mem.getGymId()))
                            .findFirst();
                    case "findTop10ByUserFirstNameContainingIgnoreCaseOrUserLastNameContainingIgnoreCase" -> {
                        String q = ((String) args[0]).toLowerCase();
                        yield membersById.values().stream()
                                .filter(mem -> mem.getUser().getFirstName().toLowerCase().contains(q)
                                        || mem.getUser().getLastName().toLowerCase().contains(q))
                                .toList();
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        FriendRequestRepository frRepo = (FriendRequestRepository) Proxy.newProxyInstance(
                FriendRequestRepository.class.getClassLoader(),
                new Class<?>[]{FriendRequestRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "save" -> {
                        FriendRequest fr = (FriendRequest) args[0];
                        if (fr.getId() == null) {
                            fr.setId(reqSeq.getAndIncrement());
                            requests.add(fr);
                        }
                        yield fr;
                    }
                    case "findBySenderMemberIdAndReceiverMemberId" -> requests.stream()
                            .filter(r -> r.getSenderMember().getId().equals(args[0])
                                    && r.getReceiverMember().getId().equals(args[1]))
                            .findFirst();
                    case "findBySenderMemberIdAndReceiverMemberIdAndStatus" -> requests.stream()
                            .filter(r -> r.getSenderMember().getId().equals(args[0])
                                    && r.getReceiverMember().getId().equals(args[1])
                                    && r.getStatus() == args[2])
                            .findFirst();
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        CustomFriendRepository cfRepo = (CustomFriendRepository) Proxy.newProxyInstance(
                CustomFriendRepository.class.getClassLoader(),
                new Class<?>[]{CustomFriendRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "save" -> {
                        CustomFriend cf = (CustomFriend) args[0];
                        if (cf.getId() == null) {
                            cf.setId(cfSeq.getAndIncrement());
                            if (cf.getCreatedAt() == null) {
                                cf.setCreatedAt(Instant.now());
                            }
                            friendships.add(cf);
                        }
                        yield cf;
                    }
                    case "existsByUserMemberIdAndFriendMemberId" -> friendships.stream()
                            .anyMatch(f -> f.getUserMember().getId().equals(args[0])
                                    && f.getFriendMember().getId().equals(args[1]));
                    case "findByUserMemberIdAndFriendMemberId" -> friendships.stream()
                            .filter(f -> f.getUserMember().getId().equals(args[0])
                                    && f.getFriendMember().getId().equals(args[1]))
                            .findFirst();
                    case "deleteByUserMemberIdAndFriendMemberId" -> {
                        friendships.removeIf(f -> f.getUserMember().getId().equals(args[0])
                                && f.getFriendMember().getId().equals(args[1]));
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        MemberContextHelper contextHelper = new MemberContextHelper(
                new JwtUtil(), new MockHttpServletRequest(), userRepo, memberRepo
        );
        MemberValidationsImpl validations = new MemberValidationsImpl();
        MemberMapperImpl mapper = new MemberMapperImpl();

        searchMemberService = new SearchMemberService(memberRepo, validations, mapper);
        sendFriendRequestService = new SendFriendRequestService(frRepo, cfRepo, memberRepo, contextHelper, validations, mapper);
        acceptFriendRequestService = new AcceptFriendRequestService(frRepo, cfRepo, contextHelper, validations, mapper);
        rejectFriendRequestService = new RejectFriendRequestService(frRepo, contextHelper, validations, mapper);
        removedFriendService = new RemovedFriendService(frRepo, cfRepo, contextHelper, validations, mapper);
        updateCustomFriendNameService = new UpdateCustomFriendNameService(cfRepo, contextHelper, validations, mapper);

        TenantContext.setCurrentTenant("gym_db_test");
        actAs(501L);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    private void actAs(final Long centralUserId) {
        currentCentralUserId = centralUserId;
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        String.valueOf(currentCentralUserId),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_MEMBER"))
                )
        );
    }

    @Test
    @DisplayName("SEARCH_MEMBER matches exact gymId first and falls back to name search")
    void searchMember_ExactAndNameFallback() {
        MemberResponse exact = searchMemberService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.SEARCH_MEMBER)
                .searchMemberRequest(SearchMemberRequest.builder().query("MEM-101").build())
                .build());
        assertThat(exact.getSearchMembersResponse().getMembers()).hasSize(1);
        assertThat(exact.getSearchMembersResponse().getMembers().get(0).getName()).isEqualTo("Bob Stone");

        MemberResponse byName = searchMemberService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.SEARCH_MEMBER)
                .searchMemberRequest(SearchMemberRequest.builder().query("alice").build())
                .build());
        assertThat(byName.getSearchMembersResponse().getMembers()).hasSize(1);
        assertThat(byName.getSearchMembersResponse().getMembers().get(0).getGymId()).isEqualTo("MEM-100");
    }

    @Test
    @DisplayName("Full lifecycle: send -> reject -> resend -> accept -> custom name -> remove")
    void fullFriendshipLifecycle() {
        // Self-request rejected
        assertThatThrownBy(() -> sendFriendRequestService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.SEND_FRIEND_REQUEST)
                .sendFriendRequest(FriendTargetRequest.builder().receiverMemberId(100L).build())
                .build()))
                .isInstanceOf(BadRequestException.class);

        // Alice sends to Bob
        sendFriendRequestService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.SEND_FRIEND_REQUEST)
                .sendFriendRequest(FriendTargetRequest.builder().receiverMemberId(101L).build())
                .build());

        // Reverse pending request from Bob to Alice rejected
        actAs(502L);
        assertThatThrownBy(() -> sendFriendRequestService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.SEND_FRIEND_REQUEST)
                .sendFriendRequest(FriendTargetRequest.builder().receiverMemberId(100L).build())
                .build()))
                .isInstanceOf(ConflictException.class);

        // Bob rejects Alice's request
        rejectFriendRequestService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.REJECT_FRIEND_REQUEST)
                .rejectFriendRequest(FriendTargetRequest.builder().senderMemberId(100L).build())
                .build());
        assertThat(requests.get(0).getStatus()).isEqualTo(FriendRequestStatus.REJECTED);

        // Alice resends (re-opens REJECTED row without constraint conflict)
        actAs(501L);
        sendFriendRequestService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.SEND_FRIEND_REQUEST)
                .sendFriendRequest(FriendTargetRequest.builder().receiverMemberId(101L).build())
                .build());
        assertThat(requests).hasSize(1);
        assertThat(requests.get(0).getStatus()).isEqualTo(FriendRequestStatus.PENDING);

        // Bob accepts -> bidirectional CustomFriend rows created
        actAs(502L);
        acceptFriendRequestService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.ACCEPT_FRIEND_REQUEST)
                .acceptFriendRequest(FriendTargetRequest.builder().senderMemberId(100L).build())
                .build());
        assertThat(friendships).hasSize(2);

        // Alice updates custom nickname for Bob
        actAs(501L);
        updateCustomFriendNameService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.ADD_CUSTOM_NAME)
                .addCustomNameRequest(CustomFriendNameRequest.builder()
                        .friendMemberId(101L).customName("Gym Bro").build())
                .build());
        assertThat(friendships.stream()
                .filter(f -> f.getUserMember().getId().equals(100L))
                .findFirst().orElseThrow().getCustomName()).isEqualTo("Gym Bro");

        // Bob removes Alice -> status REMOVED and both CustomFriend rows deleted
        actAs(502L);
        removedFriendService.execute(MemberRequest.builder()
                .memberRequestType(MemberRequestType.REMOVED_FRIEND)
                .removeFriendRequest(FriendTargetRequest.builder().friendMemberId(100L).build())
                .build());
        assertThat(requests.get(0).getStatus()).isEqualTo(FriendRequestStatus.REMOVED);
        assertThat(friendships).isEmpty();
    }
}
