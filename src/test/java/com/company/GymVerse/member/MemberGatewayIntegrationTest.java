package com.company.GymVerse.member;

import com.company.GymVerse.models.central.UserAccount;
import com.company.GymVerse.models.central.enums.AdminAuthority;
import com.company.GymVerse.models.central.enums.TenantRole;
import com.company.GymVerse.security.jwt.JwtUtil;
import com.company.GymVerse.security.jwt.TenantTokenClaims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = true)
@ActiveProfiles("test")
@DisplayName("Story 6.2: Member Unified Gateway (/api/member) Security & Routing Integration Tests")
class MemberGatewayIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    private String memberToken;
    private String adminToken;
    private String masterToken;

    @BeforeEach
    void setUp() {
        UserAccount masterAccount = UserAccount.builder()
                .id(3001L)
                .email("master@gym.com")
                .build();
        masterToken = "Bearer " + jwtUtil.generateMasterAccessToken(masterAccount);

        memberToken = "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(3002L)
                .email("member@gym.com")
                .tenantId(101L)
                .gymCode("GOLD-01")
                .tenantDbName("gymverse_tenant_gold_101")
                .role(TenantRole.MEMBER)
                .adminAuthority(AdminAuthority.NONE)
                .build());

        adminToken = "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(3003L)
                .email("admin@gym.com")
                .tenantId(101L)
                .gymCode("GOLD-01")
                .tenantDbName("gymverse_tenant_gold_101")
                .role(TenantRole.TENANT_ADMIN)
                .adminAuthority(AdminAuthority.PRIMARY)
                .build());
    }

    @Test
    @DisplayName("Unauthenticated call to /api/member returns 401 Unauthorized")
    void unauthenticated_Returns401() throws Exception {
        mockMvc.perform(post("/api/member")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"CHECK_IN\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("MASTER_ACCOUNT token attempting /api/member returns 403 Forbidden")
    void masterToken_Returns403() throws Exception {
        mockMvc.perform(post("/api/member")
                        .header("Authorization", masterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"CHECK_IN\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(containsString("Access denied")));
    }

    @Test
    @DisplayName("ROLE_TENANT_ADMIN token attempting /api/member returns 403 Forbidden")
    void adminToken_Returns403() throws Exception {
        mockMvc.perform(post("/api/member")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberRequestType\":\"CHECK_IN\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(containsString("Access denied")));
    }

    @Test
    @DisplayName("ROLE_MEMBER with null memberRequestType returns 400 Bad Request")
    void nullRequestType_Returns400() throws Exception {
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("memberRequestType must not be null")));
    }

    @Test
    @DisplayName("ROLE_MEMBER deserializes legacy requestType + FECTH_CURRENT_MEMBERSHIP alias and reaches MemberFactory")
    void legacyAlias_ReachesMemberFactory() throws Exception {
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestType\":\"FECTH_CURRENT_MEMBERSHIP\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Unsupported MemberRequestType: FETCH_CURRENT_MEMBERSHIP")));
    }
}
