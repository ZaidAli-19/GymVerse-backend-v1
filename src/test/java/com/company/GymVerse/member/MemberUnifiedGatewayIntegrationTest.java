package com.company.GymVerse.member;

import com.company.GymVerse.models.central.UserAccount;
import com.company.GymVerse.models.central.enums.AdminAuthority;
import com.company.GymVerse.models.central.enums.TenantRole;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MemberMembership;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.models.tenant.PlanTier;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.models.tenant.enums.PaymentStatus;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.multitanancy.TenantDataSourceCache;
import com.company.GymVerse.multitanancy.TenantDatabaseService;
import com.company.GymVerse.multitanancy.TenantFlywayService;
import com.company.GymVerse.multitanancy.TenantRoutingBridge;
import com.company.GymVerse.repositories.tenant.GymConfigRepository;
import com.company.GymVerse.repositories.tenant.MemberMembershipRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import com.company.GymVerse.repositories.tenant.MembershipPlanRepository;
import com.company.GymVerse.repositories.tenant.PlanTierRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = true)
@ActiveProfiles("test")
@DisplayName("Story 6.6: Full 15-Operation /api/member Unified Gateway MySQL E2E Test")
class MemberUnifiedGatewayIntegrationTest {

    private static final String TENANT_DB = "gym_db_member_e2e_001";
    private static final double GYM_LAT = 19.0760;
    private static final double GYM_LNG = 72.8777;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private TenantDatabaseService tenantDatabaseService;
    @Autowired private TenantFlywayService tenantFlywayService;
    @Autowired private TenantDataSourceCache tenantDataSourceCache;
    @Autowired private TenantRoutingBridge routingBridge;
    @Autowired private GymConfigRepository gymConfigRepository;
    @Autowired private TenantUserRepository tenantUserRepository;
    @Autowired private PlanTierRepository planTierRepository;
    @Autowired private MembershipPlanRepository membershipPlanRepository;
    @Autowired private MemberRepository memberRepository;
    @Autowired private MemberMembershipRepository memberMembershipRepository;

    private String aliceToken;
    private String bobToken;
    private String carolToken;
    private String adminToken;
    private String masterToken;
    private Long aliceId;
    private Long bobId;
    private Long carolId;
    private Long upgradePlanId;

    @BeforeEach
    void setUp() {
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
        tenantDatabaseService.createDatabase(TENANT_DB);
        tenantFlywayService.migrate(TENANT_DB);

        routingBridge.runInTenant(TENANT_DB, () -> {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            gymConfigRepository.saveAndFlush(GymConfig.builder()
                    .latitude(GYM_LAT).longitude(GYM_LNG).radius(200.0)
                    .timeZone("UTC").openingTime(LocalTime.of(5, 0)).closingTime(LocalTime.of(23, 0)).build());

            PlanTier elite = planTierRepository.findByNameIgnoreCase("ELITE").orElseThrow();
            MembershipPlan basePlan = membershipPlanRepository.saveAndFlush(MembershipPlan.builder()
                    .name("Elite Base").planTier(elite)
                    .basePrice(new BigDecimal("100.00")).finalPrice(new BigDecimal("100.00"))
                    .durationDays(30).active(true).build());
            MembershipPlan proPlan = membershipPlanRepository.saveAndFlush(MembershipPlan.builder()
                    .name("Elite Pro Annual").planTier(elite)
                    .basePrice(new BigDecimal("900.00")).finalPrice(new BigDecimal("900.00"))
                    .durationDays(365).active(true).build());
            MembershipPlan trialPlan = membershipPlanRepository.saveAndFlush(MembershipPlan.builder()
                    .name("3-Day Free Trial").planTier(elite)
                    .basePrice(BigDecimal.ZERO).finalPrice(BigDecimal.ZERO)
                    .durationDays(3).trial(true).active(true).build());
            membershipPlanRepository.saveAndFlush(MembershipPlan.builder()
                    .name("Archived Base").planTier(elite)
                    .basePrice(new BigDecimal("50.00")).finalPrice(new BigDecimal("50.00"))
                    .durationDays(30).active(false).build());
            upgradePlanId = proPlan.getId();

            TenantUser u1 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9501L).firstName("Alice").lastName("Ray")
                    .email("alice@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m1 = memberRepository.saveAndFlush(Member.builder()
                    .user(u1).joinDate(today.minusDays(5)).gymId("MEM-9501").type(MemberType.REGULAR).build());
            memberMembershipRepository.saveAndFlush(MemberMembership.builder()
                    .member(m1).plan(basePlan).priceAtPurchase(new BigDecimal("100.00"))
                    .finalPrice(new BigDecimal("100.00")).paidAmount(new BigDecimal("100.00"))
                    .paymentStatus(PaymentStatus.PAID).startDate(today.minusDays(5)).endDate(today.plusDays(25))
                    .active(true).build());
            aliceId = m1.getId();

            TenantUser u2 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9502L).firstName("Bob").lastName("Stone")
                    .email("bob@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m2 = memberRepository.saveAndFlush(Member.builder()
                    .user(u2).joinDate(today).gymId("MEM-9502").type(MemberType.TRIAL).trialEndDate(today.plusDays(3)).build());
            memberMembershipRepository.saveAndFlush(MemberMembership.builder()
                    .member(m2).plan(trialPlan).priceAtPurchase(BigDecimal.ZERO)
                    .finalPrice(BigDecimal.ZERO).paidAmount(BigDecimal.ZERO)
                    .paymentStatus(PaymentStatus.PAID).startDate(today).endDate(today.plusDays(3))
                    .active(true).trial(true).build());
            bobId = m2.getId();

            TenantUser u3 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9503L).firstName("Carol").lastName("Vance")
                    .email("carol@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m3 = memberRepository.saveAndFlush(Member.builder()
                    .user(u3).joinDate(today).gymId("MEM-9503").type(MemberType.REGULAR).build());
            carolId = m3.getId();
        });

        aliceToken = tenantToken(9501L, "alice@gym.com", TenantRole.MEMBER, AdminAuthority.NONE);
        bobToken = tenantToken(9502L, "bob@gym.com", TenantRole.MEMBER, AdminAuthority.NONE);
        carolToken = tenantToken(9503L, "carol@gym.com", TenantRole.MEMBER, AdminAuthority.NONE);
        adminToken = tenantToken(9599L, "admin@gym.com", TenantRole.TENANT_ADMIN, AdminAuthority.PRIMARY);
        masterToken = "Bearer " + jwtUtil.generateMasterAccessToken(UserAccount.builder().id(9501L).email("alice@gym.com").build());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
    }

    private String tenantToken(final Long userId, final String email, final TenantRole role, final AdminAuthority auth) {
        return "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(userId).email(email).tenantId(501L).gymCode("GOLD-05")
                .tenantDbName(TENANT_DB).role(role).adminAuthority(auth).build());
    }

    @Test
    @DisplayName("Executes all 15 /api/member operations + RBAC guards end-to-end against MySQL")
    void allFifteenMemberOperationsEndToEnd() throws Exception {
        // Security guards
        mockMvc.perform(post("/api/member").contentType(MediaType.APPLICATION_JSON).content("{\"memberRequestType\":\"CHECK_IN\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/member").header("Authorization", masterToken).contentType(MediaType.APPLICATION_JSON).content("{\"memberRequestType\":\"CHECK_IN\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/member").header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON).content("{\"memberRequestType\":\"CHECK_IN\"}"))
                .andExpect(status().isForbidden());

        // 1-2. Membership: FETCH_CURRENT_MEMBERSHIP (including legacy FECTH typo alias) & REQUEST_MEMBERSHIP
        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestType\":\"FECTH_CURRENT_MEMBERSHIP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentMembershipResponse.type").value("PAID"))
                .andExpect(jsonPath("$.currentMembershipResponse.title").value("Elite Base"))
                .andExpect(jsonPath("$.currentMembershipResponse.daysLeft").value(25));

        mockMvc.perform(post("/api/member").header("Authorization", bobToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"FETCH_CURRENT_MEMBERSHIP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentMembershipResponse.type").value("TRIAL"))
                .andExpect(jsonPath("$.currentMembershipResponse.title").value("3-Day Free Trial"))
                .andExpect(jsonPath("$.currentMembershipResponse.daysLeft").value(3))
                .andExpect(jsonPath("$.currentMembershipResponse.totalDays").value(3))
                .andExpect(jsonPath("$.currentMembershipResponse.expired").value(false));

        mockMvc.perform(post("/api/member").header("Authorization", carolToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"FETCH_CURRENT_MEMBERSHIP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("No active plan"))
                .andExpect(jsonPath("$.currentMembershipResponse.type").value("NONE"))
                .andExpect(jsonPath("$.currentMembershipResponse.title").value("No active plan"))
                .andExpect(jsonPath("$.currentMembershipResponse.daysLeft").value(0))
                .andExpect(jsonPath("$.currentMembershipResponse.expired").value(true));

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"FETCH_PLANS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planCatalogResponse.totalPlans").value(2))
                .andExpect(jsonPath("$.planCatalogResponse.plans[0].name").value("Elite Base"))
                .andExpect(jsonPath("$.planCatalogResponse.plans[1].name").value("Elite Pro Annual"));

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"REQUEST_MEMBERSHIP\",\"requestMembershipRequest\":{\"planId\":%d,\"note\":\"Upgrade\"}}".formatted(upgradePlanId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Membership request submitted successfully"));

        // 3-11. Friendship: SEARCH -> SEND (Bob & Carol) -> GET_REQUESTS -> REJECT (Carol) -> ACCEPT (Bob) -> ADD_CUSTOM_NAME -> GET_MY_FRIENDS -> GET_FRIEND_DETAIL
        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"SEARCH_MEMBER\",\"searchMemberRequest\":{\"query\":\"MEM-9502\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchMembersResponse.members[0].name").value("Bob Stone"));

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"SEND_FRIEND_REQUEST\",\"sendFriendRequest\":{\"receiverMemberId\":%d}}".formatted(bobId)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member").header("Authorization", carolToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"SEND_FRIEND_REQUEST\",\"sendFriendRequest\":{\"receiverMemberId\":%d}}".formatted(aliceId)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"GET_FRIEND_REQUESTS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friendRequestsResponse.receivedRequestsList.length()").value(1))
                .andExpect(jsonPath("$.friendRequestsResponse.sentRequestsList.length()").value(1));

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"REJECT_FRIEND_REQUEST\",\"rejectFriendRequest\":{\"senderMemberId\":%d}}".formatted(carolId)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member").header("Authorization", bobToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"ACCEPT_FRIEND_REQUEST\",\"acceptFriendRequest\":{\"senderMemberId\":%d}}".formatted(aliceId)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"ADD_CUSTOM_NAME\",\"addCustomNameRequest\":{\"friendMemberId\":%d,\"customName\":\"Iron Partner\"}}".formatted(bobId)))
                .andExpect(status().isOk());

        // 12-15. Attendance: CHECK_IN (Alice & Bob), CHECK_OUT (Alice), AUTO_CHECK_OUT (Bob), FETCH_ATTENDANCE_HISTORY
        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"CHECK_IN\",\"checkInRequest\":{\"latitude\":19.0760,\"longitude\":72.8777}}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/member").header("Authorization", bobToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"CHECK_IN\",\"checkInRequest\":{\"latitude\":19.0760,\"longitude\":72.8777}}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"GET_MY_FRIENDS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friendsDashboardResponse.friends[0].inGymNow").value(true))
                .andExpect(jsonPath("$.friendsDashboardResponse.friends[0].currentStreak").value(1));

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"CHECK_OUT\",\"checkOutRequest\":{\"latitude\":19.0760,\"longitude\":72.8777}}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/member").header("Authorization", bobToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"AUTO_CHECK_OUT\",\"autoCheckOutRequest\":{\"latitude\":19.2000,\"longitude\":72.8777}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkOutResponse.autoCheckedOut").value(true));

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"GET_FRIEND_DETAIL\",\"friendDetailRequest\":{\"friendMemberId\":%d}}".formatted(bobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friendDetailResponse.togetherCheckIns").value(1))
                .andExpect(jsonPath("$.friendDetailResponse.togetherCheckOuts").value(1));

        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"FETCH_ATTENDANCE_HISTORY\",\"fetchAttendanceHistoryRequest\":{\"attendanceRange\":\"WEEK\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendanceHistoryResponse.present").value(1));

        // 15th operation: REMOVED_FRIEND
        mockMvc.perform(post("/api/member").header("Authorization", aliceToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"REMOVED_FRIEND\",\"removeFriendRequest\":{\"friendMemberId\":%d}}".formatted(bobId)))
                .andExpect(status().isOk());
    }
}
