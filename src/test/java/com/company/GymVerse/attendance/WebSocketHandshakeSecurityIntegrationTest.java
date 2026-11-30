package com.company.GymVerse.attendance;

import com.company.GymVerse.attendance.dto.LiveAttendanceBroadcast;
import com.company.GymVerse.attendance.dto.LiveAttendanceEvent;
import com.company.GymVerse.messaging.kafka.listeners.LiveAttendanceEventListener;
import com.company.GymVerse.models.central.UserAccount;
import com.company.GymVerse.models.central.enums.AdminAuthority;
import com.company.GymVerse.models.central.enums.TenantRole;
import com.company.GymVerse.security.jwt.JwtUtil;
import com.company.GymVerse.security.jwt.TenantTokenClaims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.time.Instant;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Story 6.7: Protected /ws Handshake & STOMP Live Broadcast Integration Tests")
class WebSocketHandshakeSecurityIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private LiveAttendanceEventListener liveAttendanceEventListener;

    @Test
    @DisplayName("/ws HTTP handshake rejects unauthenticated, refresh, and MASTER_ACCOUNT tokens")
    void wsHandshakeEnforcesTenantScopedJwt() throws Exception {
        String masterToken = jwtUtil.generateMasterAccessToken(
                UserAccount.builder().id(1L).email("master@gym.com").build());
        String refreshToken = jwtUtil.generateTenantRefreshToken(TenantTokenClaims.builder()
                .userId(2L).email("admin@gym.com").tenantId(10L).gymCode("IRON-10")
                .tenantDbName("gym_db_ws_10").role(TenantRole.TENANT_ADMIN).adminAuthority(AdminAuthority.PRIMARY).build());
        String tenantAdminToken = jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(2L).email("admin@gym.com").tenantId(10L).gymCode("IRON-10")
                .tenantDbName("gym_db_ws_10").role(TenantRole.TENANT_ADMIN).adminAuthority(AdminAuthority.PRIMARY).build());

        mockMvc.perform(get("/ws"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/ws").param("token", refreshToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/ws").header("Authorization", "Bearer " + masterToken))
                .andExpect(status().isForbidden());

        // Valid TENANT_ACCOUNT token via ?token= passes Spring Security (WebSocket handler returns 400 without Upgrade header)
        int statusCode = mockMvc.perform(get("/ws").param("token", tenantAdminToken))
                .andReturn().getResponse().getStatus();
        assertThat(statusCode).isNotIn(401, 403);
    }

    @Test
    @DisplayName("STOMP client authenticates via /ws?token= handshake and receives live attendance broadcast")
    void liveStompSubscriptionReceivesBroadcast() throws Exception {
        String tenantDb = "gym_db_ws_live";
        String gymCode = "LIVE-20";
        String tenantToken = jwtUtil.generateTenantAccessToken(TenantTokenClaims.builder()
                .userId(20L).email("admin@live.com").tenantId(20L).gymCode(gymCode)
                .tenantDbName(tenantDb).role(TenantRole.TENANT_ADMIN).adminAuthority(AdminAuthority.PRIMARY).build());

        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.getObjectMapper().findAndRegisterModules();
        stompClient.setMessageConverter(converter);

        BlockingQueue<LiveAttendanceBroadcast> received = new ArrayBlockingQueue<>(1);
        StompSession session = stompClient
                .connectAsync("ws://localhost:" + port + "/ws?token=" + tenantToken, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);

        try {
            session.subscribe("/topic/live-attendance/" + gymCode, new StompFrameHandler() {
                @Override
                public Type getPayloadType(final StompHeaders headers) {
                    return LiveAttendanceBroadcast.class;
                }

                @Override
                public void handleFrame(final StompHeaders headers, final Object payload) {
                    if (payload instanceof LiveAttendanceBroadcast broadcast) {
                        received.offer(broadcast);
                    }
                }
            });

            // Trigger listener broadcast (simulates Kafka consumer arrival)
            Thread.sleep(150);
            liveAttendanceEventListener.consumeLiveAttendanceEvent(LiveAttendanceEvent.builder()
                    .tenantDbName(tenantDb)
                    .gymCode(gymCode)
                    .eventType(LiveAttendanceEvent.EventType.CHECK_IN)
                    .memberId(77L)
                    .gymId("MEM-077")
                    .fullName("John Connor")
                    .checkInTime(Instant.now())
                    .build());

            LiveAttendanceBroadcast message = received.poll(5, TimeUnit.SECONDS);
            assertThat(message).isNotNull();
            assertThat(message.getGymCode()).isEqualTo(gymCode);
            assertThat(message.getEventType()).isEqualTo(LiveAttendanceEvent.EventType.CHECK_IN);
            assertThat(message.getMember().getFullName()).isEqualTo("John Connor");
        } finally {
            if (session.isConnected()) {
                session.disconnect();
            }
            stompClient.stop();
        }
    }
}
