package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.models.central.enums.AdminAuthority;
import com.company.GymVerse.models.central.enums.TenantRole;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.multitanancy.TenantDataSourceCache;
import com.company.GymVerse.multitanancy.TenantDatabaseService;
import com.company.GymVerse.multitanancy.TenantFlywayService;
import com.company.GymVerse.multitanancy.TenantRoutingBridge;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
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

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = true)
@ActiveProfiles("test")
@DisplayName("Story 6.4: Friendship Lifecycle End-to-End MySQL Integration Test")
class FriendshipLifecycleIntegrationTest {

    private static final String TENANT_DB = "gym_db_mem_friend_test_001";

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
    private TenantUserRepository tenantUserRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private CustomFriendRepository customFriendRepository;

    private String aliceToken;
    private String bobToken;
    private Long aliceMemberId;
    private Long bobMemberId;

    @BeforeEach
    void setUp() {
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
        tenantDatabaseService.createDatabase(TENANT_DB);
        tenantFlywayService.migrate(TENANT_DB);

        routingBridge.runInTenant(TENANT_DB, () -> {
            TenantUser u1 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9301L).firstName("Alice").lastName("Ray")
                    .email("alice@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m1 = memberRepository.saveAndFlush(Member.builder()
                    .user(u1).joinDate(LocalDate.now()).gymId("MEM-9301").type(MemberType.REGULAR).build());
            aliceMemberId = m1.getId();

            TenantUser u2 = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9302L).firstName("Bob").lastName("Stone")
                    .email("bob@gym.com").role(TenantRole.MEMBER).active(true).build());
            Member m2 = memberRepository.saveAndFlush(Member.builder()
                    .user(u2).joinDate(LocalDate.now()).gymId("MEM-9302").type(MemberType.REGULAR).build());
            bobMemberId = m2.getId();
        });

        aliceToken = "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(9301L).email("alice@gym.com").tenantId(301L)
                .gymCode("GOLD-03").tenantDbName(TENANT_DB)
                .role(TenantRole.MEMBER).adminAuthority(AdminAuthority.NONE).build());

        bobToken = "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(9302L).email("bob@gym.com").tenantId(301L)
                .gymCode("GOLD-03").tenantDbName(TENANT_DB)
                .role(TenantRole.MEMBER).adminAuthority(AdminAuthority.NONE).build());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
    }

    @Test
    @DisplayName("Executes SEARCH_MEMBER, SEND/REJECT/RESEND/ACCEPT, ADD_CUSTOM_NAME, and REMOVED_FRIEND against MySQL")
    void endToEndFriendshipLifecycleViaApiMember() throws Exception {
        // 1. Search by gymId
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "SEARCH_MEMBER",
                                  "searchMemberRequest": { "query": "MEM-9302" }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchMembersResponse.members[0].name").value("Bob Stone"));

        // 2. Alice sends request to Bob
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "SEND_FRIEND_REQUEST",
                                  "sendFriendRequest": { "receiverMemberId": %d }
                                }
                                """.formatted(bobMemberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Friend request sent"));

        // 3. Bob rejects, Alice resends (verifying uq_fr_sender_receiver re-open in MySQL)
        mockMvc.perform(post("/api/member")
                        .header("Authorization", bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "REJECT_FRIEND_REQUEST",
                                  "rejectFriendRequest": { "senderMemberId": %d }
                                }
                                """.formatted(aliceMemberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Friend request rejected"));

        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "SEND_FRIEND_REQUEST",
                                  "sendFriendRequest": { "receiverMemberId": %d }
                                }
                                """.formatted(bobMemberId)))
                .andExpect(status().isOk());

        // 4. Bob accepts
        mockMvc.perform(post("/api/member")
                        .header("Authorization", bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "ACCEPT_FRIEND_REQUEST",
                                  "acceptFriendRequest": { "senderMemberId": %d }
                                }
                                """.formatted(aliceMemberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Friend request accepted"));

        // 5. Alice sets custom nickname
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "ADD_CUSTOM_NAME",
                                  "addCustomNameRequest": { "friendMemberId": %d, "customName": "Spotter" }
                                }
                                """.formatted(bobMemberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Custom name updated successfully"));

        routingBridge.runInTenant(TENANT_DB, () -> {
            assertThat(customFriendRepository.findByUserMemberIdAndFriendMemberId(aliceMemberId, bobMemberId))
                    .isPresent()
                    .get()
                    .extracting("customName")
                    .isEqualTo("Spotter");
        });

        // 6. Remove friend
        mockMvc.perform(post("/api/member")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "REMOVED_FRIEND",
                                  "removeFriendRequest": { "friendMemberId": %d }
                                }
                                """.formatted(bobMemberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Friend removed successfully"));

        routingBridge.runInTenant(TENANT_DB, () -> {
            assertThat(customFriendRepository.existsByUserMemberIdAndFriendMemberId(aliceMemberId, bobMemberId)).isFalse();
            assertThat(customFriendRepository.existsByUserMemberIdAndFriendMemberId(bobMemberId, aliceMemberId)).isFalse();
        });
    }
}
