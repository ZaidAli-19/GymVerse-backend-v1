---
id: "story-6.7"
epic_id: "epic-phase-6-member"
title: "Live Attendance Kafka Pipeline, Redis Hash Store & Protected WebSocket Broadcast"
status: "ready-for-development"
type: "feature"
created_at: "2026-11-30"
dependencies:
  - "story-6.1"
  - "story-6.2"
  - "story-6.3"
files_to_modify:
  - "src/main/resources/application.yaml"
  - "src/main/java/com/company/GymVerse/config/SecurityConfig.java"
  - "src/main/java/com/company/GymVerse/security/jwt/JwtFilter.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceTrackingServiceImpl.java"
files_to_create:
  - "src/main/java/com/company/GymVerse/config/WebSocketConfig.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/LiveAttendanceEvent.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/LiveAttendanceBroadcast.java"
  - "src/main/java/com/company/GymVerse/attendance/service/LiveAttendanceCacheService.java"
  - "src/main/java/com/company/GymVerse/attendance/listener/LiveAttendanceTransactionalRelay.java"
  - "src/main/java/com/company/GymVerse/messaging/kafka/listeners/LiveAttendanceEventListener.java"
  - "src/test/java/com/company/GymVerse/attendance/service/LiveAttendancePipelineTest.java"
  - "src/test/java/com/company/GymVerse/attendance/WebSocketHandshakeSecurityIntegrationTest.java"
---

# Story 6.7: Live Attendance Kafka Pipeline, Redis Hash Store & Protected WebSocket Broadcast

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **Keep It Simple (No Overengineering)**:
>    - Mirror the existing lightweight Kafka pattern in [`OtpServiceImpl.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/otp/serviceImpl/OtpServiceImpl.java) and [`OtpEmailListener.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/messaging/kafka/listeners/OtpEmailListener.java).
>    - Server-to-client WebSocket broadcasts **only** via `SimpMessagingTemplate.convertAndSend(...)` — **do NOT create any `@MessageMapping` controller**.
>    - Protect `/ws/**` at the **HTTP handshake layer** (demanding a valid `TENANT_ACCOUNT` JWT) plus a lightweight tenant check on `SUBSCRIBE` so Tenant A cannot subscribe to Tenant B's live stream.

---

## 1. User Story

**As a** gym administrator (and member-facing live occupancy consumer),  
**I want** check-in, check-out, and auto-check-out events to publish via Kafka into a tenant-scoped Redis live store and broadcast over a protected WebSocket topic,  
**So that** the frontend receives real-time live member count and presence updates without polling the database.

---

## 2. Architecture & Simplified Design

### 2.1 End-to-End Flow
```text
AttendanceTrackingServiceImpl (checkIn / checkOut / autoCheckOut)
  └─▶ Commits MySQL Attendance row (source of truth)
  └─▶ ApplicationEventPublisher.publishEvent(LiveAttendanceEvent)
        └─▶ @TransactionalEventListener(AFTER_COMMIT)
              └─▶ KafkaTemplate.send("attendance-events", tenantDbName, event)
                    └─▶ @KafkaListener LiveAttendanceEventListener
                          ├─▶ LiveAttendanceCacheService (Redis Hash HSET / HDEL + HLEN)
                          └─▶ SimpMessagingTemplate.convertAndSend("/topic/live-attendance/" + tenantDbName, broadcast)
```

### 2.2 Redis Data Structure (Zero Counter Drift)
- Use `RedisTemplate<String, String>` (already configured in [`RedisConfig.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/config/RedisConfig.java)) with one **Redis Hash** per tenant:
  - **Key:** `gymverse:live:attendance:{tenantDbName}`
  - **Field:** `{memberId}`
  - **Value:** JSON-serialized member summary (`memberId`, `gymId`, `fullName`, `tierName`, `themeKey`, `membershipStatus`, `checkInTime`)
- **Operations:**
  - `CHECK_IN` -> `HSET` (idempotent: duplicate Kafka delivery overwrites the same member field instead of double-counting).
  - `CHECK_OUT` / `AUTO_CHECK_OUT` -> `HDEL`.
  - Live count -> `redisTemplate.opsForHash().size(key)` (`HLEN`).
- Include graceful exception logging/fallback if Redis or Kafka is temporarily unreachable so check-in/check-out HTTP requests never fail due to async telemetry.

### 2.3 WebSocket Endpoint & Handshake Security
1. **`WebSocketConfig.java`**:
   - `@EnableWebSocketMessageBroker`
   - `enableSimpleBroker("/topic")`
   - `registerStompEndpoints("/ws")` (with `.setAllowedOriginPatterns("*")` and SockJS fallback `.withSockJS()` / native WebSocket support).
   - No `@MessageMapping` methods; broadcasting happens purely through `SimpMessagingTemplate.convertAndSend("/topic/live-attendance/" + tenantDbName, broadcast)`.
2. **HTTP Handshake Protection (`SecurityConfig.java` + `JwtFilter.java`)**:
   - In [`SecurityConfig.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/config/SecurityConfig.java): protect `/ws/**` requiring `hasAnyRole("TENANT_ADMIN", "MEMBER")` (because `MASTER_ACCOUNT` tokens carry empty authorities in `JwtFilter`, this strictly requires a `TENANT_ACCOUNT` token!).
   - In [`JwtFilter.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/security/jwt/JwtFilter.java): keep standard `Authorization: Bearer <JWT>` handling, and **only on `/ws/**` requests** allow `?token=<TENANT_JWT>` query parameter fallback when no `Authorization` header is sent (required by browser native `WebSocket` APIs).
   - Register a lightweight `HandshakeInterceptor` + `SUBSCRIBE` `ChannelInterceptor` on `WebSocketConfig` that captures the authenticated HTTP handshake's `tenantDbName` into session attributes and verifies a client's `/topic/live-attendance/{tenantDbName}` subscription matches their own `tenantDbName`.

---

## 3. Acceptance Criteria

1. `checkIn`, `checkOut`, and `autoCheckOut` in `AttendanceTrackingServiceImpl` emit `LiveAttendanceEvent` **only after transaction commit** (`AFTER_COMMIT`), keyed by `tenantDbName`.
2. `LiveAttendanceEventListener` updates the tenant-scoped Redis Hash (`HSET`/`HDEL`), computes `liveCount = size()`, and pushes `LiveAttendanceBroadcast` via `SimpMessagingTemplate.convertAndSend("/topic/live-attendance/" + tenantDbName, ...)`.
3. Duplicate `CHECK_IN` events for the same `memberId` do not inflate `liveCount`.
4. `/ws/**` rejects unauthenticated (`401`) and `MASTER_ACCOUNT` (`403`) HTTP handshake requests, accepts valid `TENANT_ACCOUNT` JWTs (via `Authorization` header or `/ws?token=...`), and blocks subscribing to another tenant's topic.
5. Unit tests + MockMvc/WebSocket integration tests verify the pipeline and security rules cleanly without requiring an external Kafka broker running during CI/Maven test execution.
