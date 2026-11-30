package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.models.central.enums.AdminAuthority;
import com.company.GymVerse.models.central.enums.TenantRole;
import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.FriendRequest;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.FriendRequestStatus;
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.multitanancy.TenantDataSourceCache;
import com.company.GymVerse.multitanancy.TenantDatabaseService;
import com.company.GymVerse.multitanancy.TenantFlywayService;
import com.company.GymVerse.multitanancy.TenantRoutingBridge;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendRequestRepository;
import com.company.GymVerse.repositories.tenant.GymConfigRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import com.company.GymVerse.repositories.tenant.TenantUserRepository;
import com.company.GymVerse.security.jwt.JwtUtil;
import com.company.GymVerse.security.jwt.TenantTokenClaims;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = true)
@ActiveProfiles("test")
@DisplayName("Story 6.5: Friends Dashboard, Detail & Real Check-In/Out Streak MySQL Integration Test")
class FriendsDashboardIntegrationTest {

    private static final String TENANT_DB = "gym_db_mem_dash_test_001";
    private static final double GYM_LAT = 19.0760;
    private static final double GYM_LNG = 72.8777;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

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
    private MemberRepository memberRepository;

    @Autowired
    private CustomFriendRepository customFriendRepository;

    @Autowired
    private FriendRequestRepository friendRequestRepository;

    private String aliceToken;
    private String bobToken;
    private Long bobMemberId;

    @BeforeEach
    void setUp() {
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
        tenantDatabaseService.createDatabase(TENANT_DB);
        tenantFlywayService.migrate(TENANT_DB);

        routingBridge.runInTenant(TENANT_DB, () -> {
            gymConfigRepository.saveAndFlush(GymConfig.builder()
                    .latitude(GYM_LAT).longitude(GYM_LNG).radius(200.0)
                    .timeZone("UTC").openingTime(LocalTime.of(5, 0)).closingTime(LocalTime.of(23, 0)).build());

            TenantUser u1 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9401L).firstName("Alice").lastName("Ray")
                    .email("alice@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m1 = memberRepository.saveAndFlush(Member.builder()
                    .user(u1).joinDate(LocalDate.now()).gymId("MEM-9401").type(MemberType.REGULAR).build());

            TenantUser u2 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9402L).firstName("Bob").lastName("Stone")
                    .email("bob@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m2 = memberRepository.saveAndFlush(Member.builder()
                    .user(u2).joinDate(LocalDate.now()).gymId("MEM-9402").type(MemberType.REGULAR).build());
            bobMemberId = m2.getId();

            TenantUser u3 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9403L).firstName("Carol").lastName("Vance")
                    .email("carol@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m3 = memberRepository.saveAndFlush(Member.builder()
                    .user(u3).joinDate(LocalDate.now()).gymId("MEM-9403").type(MemberType.REGULAR).build());

            customFriendRepository.saveAndFlush(CustomFriend.builder()
                    .userMember(m1).friendMember(m2).customName("Iron Buddy").createdAt(Instant.now()).build());
            customFriendRepository.saveAndFlush(CustomFriend.builder()
                    .userMember(m2).friendMember(m1).createdAt(Instant.now()).build());

            friendRequestRepository.saveAndFlush(FriendRequest.builder()
                    .senderMember(m3).receiverMember(m1).status(FriendRequestStatus.PENDING).build());
        });

        aliceToken = "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(9401L).email("alice@gym.com").tenantId(401L)
                .gymCode("GOLD-04").tenantDbName(TENANT_DB)
                .role(TenantRole.MEMBER).adminAuthority(AdminAuthority.NONE).build());

        bobToken = "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(9402L).email("bob@gym.com").tenantId(401L)
                .gymCode("GOLD-04").tenantDbName(TENANT_DB)
                .role(TenantRole.MEMBER).adminAuthority(AdminAuthority.NONE).build());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
    }

    @Test
    @DisplayName("Check-ins & check-outs update FriendStreak and surface live inGymNow in GET_MY_FRIENDS & GET_FRIEND_DETAIL")
    void endToEndStreaksAndDashboardAgainstMysql() throws Exception {
        // Both Alice and Bob check in inside gym -> streak = 1, togetherCheckIns = 1, Bob is inGymNow = true
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "memberRequestType": "CHECK_IN", "checkInRequest": { "latitude": 19.0760, "longitude": 72.8777 } }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member")
                        .header("Authorization", bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "memberRequestType": "CHECK_IN", "checkInRequest": { "latitude": 19.0760, "longitude": 72.8777 } }
                                """))
                .andExpect(status().isOk());

        // Alice checks GET_FRIEND_REQUESTS
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"GET_FRIEND_REQUESTS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friendRequestsResponse.receivedRequestsList[0].name").value("Carol Vance"));

        // Alice checks GET_MY_FRIENDS -> Bob inGymNow = true, currentStreak = 1, custom name Iron Buddy
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"GET_MY_FRIENDS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friendsDashboardResponse.totalFriends").value(1))
                .andExpect(jsonPath("$.friendsDashboardResponse.receivedRequests").value(1))
                .andExpect(jsonPath("$.friendsDashboardResponse.friends[0].name").value("Iron Buddy"))
                .andExpect(jsonPath("$.friendsDashboardResponse.friends[0].inGymNow").value(true))
                .andExpect(jsonPath("$.friendsDashboardResponse.friends[0].togetherCheckIns").value(1))
                .andExpect(jsonPath("$.friendsDashboardResponse.friends[0].currentStreak").value(1));

        // Both check out -> togetherCheckOuts = 1 and Bob inGymNow = false
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "memberRequestType": "CHECK_OUT", "checkOutRequest": { "latitude": 19.0760, "longitude": 72.8777 } }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member")
                        .header("Authorization", bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "memberRequestType": "CHECK_OUT", "checkOutRequest": { "latitude": 19.0760, "longitude": 72.8777 } }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "GET_FRIEND_DETAIL",
                                  "friendDetailRequest": { "friendMemberId": %d }
                                }
                                """.formatted(bobMemberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friendDetailResponse.name").value("Bob Stone"))
                .andExpect(jsonPath("$.friendDetailResponse.customName").value("Iron Buddy"))
                .andExpect(jsonPath("$.friendDetailResponse.inGymNow").value(false))
                .andExpect(jsonPath("$.friendDetailResponse.togetherCheckIns").value(1))
                .andExpect(jsonPath("$.friendDetailResponse.togetherCheckOuts").value(1))
                .andExpect(jsonPath("$.friendDetailResponse.currentStreak").value(1))
                .andExpect(jsonPath("$.friendDetailResponse.bestStreak").value(1));
    }
}
