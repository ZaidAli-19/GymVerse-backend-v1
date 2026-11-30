package com.company.GymVerse.config;

import com.company.GymVerse.messaging.kafka.listeners.LiveAttendanceEventListener;
import com.company.GymVerse.multitanancy.TenantContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Simple server-to-client STOMP WebSocket configuration for live attendance broadcasts.
 * Handshake authentication is enforced at HTTP {@code /ws} via {@code SecurityConfig} and {@code JwtFilter},
 * while {@code SUBSCRIBE} frames validate tenant isolation using the handshake session tenant attribute.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String ATTR_TENANT_DB = "tenantDbName";

    @Override
    public void configureMessageBroker(final MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
    }

    @Override
    public void registerStompEndpoints(final StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .addInterceptors(tenantHandshakeInterceptor());
    }

    @Override
    public void configureClientInboundChannel(final ChannelRegistration registration) {
        registration.interceptors(tenantSubscribeInterceptor());
    }

    @Bean
    public HandshakeInterceptor tenantHandshakeInterceptor() {
        return new HandshakeInterceptor() {
            @Override
            public boolean beforeHandshake(
                    final ServerHttpRequest request,
                    final ServerHttpResponse response,
                    final WebSocketHandler wsHandler,
                    final Map<String, Object> attributes
            ) {
                String tenantDb = TenantContext.getCurrentTenant();
                if (tenantDb == null || tenantDb.isBlank()) {
                    return false;
                }
                attributes.put(ATTR_TENANT_DB, tenantDb);
                return true;
            }

            @Override
            public void afterHandshake(
                    final ServerHttpRequest request,
                    final ServerHttpResponse response,
                    final WebSocketHandler wsHandler,
                    final Exception exception
            ) {
                // No-op
            }
        };
    }

    @Bean
    public ChannelInterceptor tenantSubscribeInterceptor() {
        return new ChannelInterceptor() {
            @Override
            public Message<?> preSend(final Message<?> message, final MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor != null && StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                    String destination = accessor.getDestination();
                    if (destination != null && destination.startsWith(LiveAttendanceEventListener.LIVE_ATTENDANCE_TOPIC_PREFIX)) {
                        String requestedTenant = destination.substring(LiveAttendanceEventListener.LIVE_ATTENDANCE_TOPIC_PREFIX.length());
                        Map<String, Object> sessionAttrs = accessor.getSessionAttributes();
                        String sessionTenant = sessionAttrs != null ? (String) sessionAttrs.get(ATTR_TENANT_DB) : null;
                        if (sessionTenant == null || sessionTenant.isBlank() || !sessionTenant.equals(requestedTenant)) {
                            throw new AccessDeniedException("Cannot subscribe to another tenant's live attendance topic");
                        }
                    }
                }
                return message;
            }
        };
    }
}
