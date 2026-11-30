package com.company.GymVerse.member.service.attendance;

import com.company.GymVerse.models.central.enums.AdminAuthority;
import com.company.GymVerse.models.central.enums.TenantRole;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.multitanancy.TenantDataSourceCache;
import com.company.GymVerse.multitanancy.TenantDatabaseService;
import com.company.GymVerse.multitanancy.TenantFlywayService;
import com.company.GymVerse.multitanancy.TenantRoutingBridge;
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

import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = true)
@ActiveProfiles("test")
@DisplayName("Story 6.3: Member Attendance Gateway End-to-End MySQL Integration Test")
class MemberAttendanceIntegrationTest {

    private static final String TENANT_DB = "gym_db_mem_att_test_001";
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

    private String memberToken;

    @BeforeEach
    void setUp() {
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
        tenantDatabaseService.createDatabase(TENANT_DB);
        tenantFlywayService.migrate(TENANT_DB);

        routingBridge.runInTenant(TENANT_DB, () -> {
            gymConfigRepository.saveAndFlush(GymConfig.builder()
                    .latitude(GYM_LAT)
                    .longitude(GYM_LNG)
                    .radius(200.0)
                    .timeZone("UTC")
                    .openingTime(LocalTime.of(5, 0))
                    .closingTime(LocalTime.of(23, 0))
                    .build());

            TenantUser user = tenantUserRepository.saveAndFlush(TenantUser.builder()
                    .centralUserId(9201L)
                    .firstName("Sam")
                    .lastName("Vance")
                    .email("sam@gym.com")
                    .role(TenantRole.MEMBER)
                    .active(true)
                    .build());

            memberRepository.saveAndFlush(Member.builder()
                    .user(user)
                    .joinDate(LocalDate.now().minusDays(5))
                    .gymId("MEM-9201")
                    .type(MemberType.REGULAR)
                    .build());
        });

        memberToken = "Bearer " + jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(9201L)
                .email("sam@gym.com")
                .tenantId(201L)
                .gymCode("GOLD-02")
                .tenantDbName(TENANT_DB)
                .role(TenantRole.MEMBER)
                .adminAuthority(AdminAuthority.NONE)
                .build());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        tenantDataSourceCache.evict(TENANT_DB);
        tenantDatabaseService.dropDatabase(TENANT_DB);
    }

    @Test
    @DisplayName("Executes CHECK_IN, duplicate guard, CHECK_OUT, AUTO_CHECK_OUT, and FETCH_ATTENDANCE_HISTORY via /api/member")
    void endToEndMemberAttendanceViaApiGateway() throws Exception {
        // 1. Outside radius check-in -> 400
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "CHECK_IN",
                                  "checkInRequest": { "latitude": 19.2000, "longitude": 72.8777 }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("User is outside gym radius"));

        // 2. Inside radius check-in -> 200
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "CHECK_IN",
                                  "checkInRequest": { "latitude": 19.0760, "longitude": 72.8777 }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Checked in successfully"))
                .andExpect(jsonPath("$.checkInResponse.checkInTime").isNotEmpty());

        // 3. Duplicate check-in -> 409 Conflict
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "CHECK_IN",
                                  "checkInRequest": { "latitude": 19.0760, "longitude": 72.8777 }
                                }
                                """))
                .andExpect(status().isConflict());

        // 4. Manual check-out inside radius -> 200
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "CHECK_OUT",
                                  "checkOutRequest": { "latitude": 19.0760, "longitude": 72.8777 }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Checked out successfully"))
                .andExpect(jsonPath("$.checkOutResponse.autoCheckedOut").value(false));

        // 5. Re-check-in then AUTO_CHECK_OUT outside radius -> 200
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "CHECK_IN",
                                  "checkInRequest": { "latitude": 19.0760, "longitude": 72.8777 }
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "AUTO_CHECK_OUT",
                                  "autoCheckOutRequest": { "latitude": 19.2000, "longitude": 72.8777 }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Auto checked out successfully"))
                .andExpect(jsonPath("$.checkOutResponse.autoCheckedOut").value(true));

        // 6. FETCH_ATTENDANCE_HISTORY WEEK -> 200
        mockMvc.perform(post("/api/member")
                        .header("Authorization", memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberRequestType": "FETCH_ATTENDANCE_HISTORY",
                                  "fetchAttendanceHistoryRequest": { "attendanceRange": "WEEK" }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Attendance history fetched successfully"))
                .andExpect(jsonPath("$.attendanceHistoryResponse.range").value("WEEK"))
                .andExpect(jsonPath("$.attendanceHistoryResponse.present").value(1))
                .andExpect(jsonPath("$.attendanceHistoryResponse.dailyBreakdown.length()").value(7));
    }
}
