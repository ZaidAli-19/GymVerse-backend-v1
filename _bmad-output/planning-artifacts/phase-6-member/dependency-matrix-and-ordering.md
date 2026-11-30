# Phase 6: Tenant Member Module & Reusable Geofence Attendance — Dependency Matrix & Ordering

This document defines the dependency graph, critical path, and recommended implementation order for **Phase 6** of `GymVerse-Backend-v2`.

---

## 1. Story Dependency Matrix

| Story ID | Story Title | Immediate Dependencies | Cross-Cutting Dependencies | Blocks / Enables |
| :--- | :--- | :--- | :--- | :--- |
| **Story 6.1** | **Reusable Attendance Engine (`com.company.GymVerse.attendance`), Geofencing & Live Query Port** | Phase 5 Complete (`AttendanceQueryPort`, `V1`/`V2` schema, `GymConfig`, `Attendance`) | `AttendanceRepository`, `MemberRepository`, `MemberMembershipRepository`, `TenantUserRepository`, `MembershipCalculationHelper` | Story 6.3 (`member/attendance`), Story 6.5 (`inGymNow`), activates all Phase 5 `tenantAdmin` live metrics |
| **Story 6.2** | **Member Module Gateway Core (`/api/member`), Security & Member Context Infrastructure** | Phase 4 (`JwtFilter`, `TENANT_ACCOUNT` + `ROLE_MEMBER`) | `SecurityConfig`, `TenantUserRepository`, `MemberRepository`, `GlobalExceptionHandler` | Stories 6.3, 6.4, 6.5, 6.6 |
| **Story 6.3** | **Member Attendance Gateway Operations (`CHECK_IN`, `CHECK_OUT`, `AUTO_CHECK_OUT`, `FETCH_ATTENDANCE_HISTORY`)** | Stories 6.1, 6.2 | `AttendanceTrackingService`, `MemberContextHelper`, `MemberMapper`, `FriendStreakService` (or streak hook) | Story 6.5 (live attendance & check-in/check-out streak updates), Story 6.6 |
| **Story 6.4** | **Friendship Lifecycle: Member Search, Friend Requests & Custom Nicknames** | Story 6.2 | `MemberRepository`, `FriendRequestRepository`, `CustomFriendRepository`, `MemberContextHelper` | Story 6.5 (friends dashboard & detail depend on accepted `CustomFriend` pairs), Story 6.6 |
| **Story 6.5** | **Friends Dashboard, Friend Gym-Together Detail & Friend Streak Engine** | Stories 6.1, 6.2, 6.3, 6.4 | `FriendStreakService`, `AttendanceQueryPort` (batch live check), `CustomFriendRepository`, `FriendRequestRepository`, `FriendStreakRepository` | Story 6.6 (wires check-in/check-out streak updates cleanly end-to-end) |
| **Story 6.6** | **Member Membership Operations, E2E `/api/member` Suite & `docs/payloads.md`** | Stories 6.2, 6.3, 6.4, 6.5 | `MemberMembershipRepository`, `MembershipPlanRepository`, `MembershipRequestRepository`, `MembershipCalculationHelper`, `docs/payloads.md` | Completes core `/api/member` REST operations |
| **Story 6.7** | **Live Attendance Kafka Pipeline, Redis Hash Store & Protected WebSocket Broadcast** | Stories 6.1, 6.2, 6.3 | `KafkaTemplate`, `RedisTemplate`, `SimpMessagingTemplate`, `SecurityConfig`, `JwtFilter`, `WebSocketConfig` | Real-time push & Redis live attendance store for Story 6.8 |
| **Story 6.8** | **Redis-Backed Live Dashboard & Roster Queries, Batch Lookup & API Docs** | Stories 6.1, 6.7 | `AttendanceQueryServiceImpl`, `LiveAttendanceCacheService`, `AttendanceRepository`, `FetchMembersService`, `docs/payloads.md` | Completes Phase 6 real-time live attendance release |

---

## 2. Dependency Graph & Critical Path

```mermaid
graph TD
    S61["Story 6.1: Reusable Attendance Engine & Live Port"]
    S62["Story 6.2: Member Gateway Core & Security"]
    S63["Story 6.3: Member Attendance Gateway"]
    S64["Story 6.4: Friendship Search, Requests & Nicknames"]
    S65["Story 6.5: Friends Dashboard, Detail & Streaks"]
    S66["Story 6.6: Membership Ops, E2E Suite & Payloads Docs"]
    S67["Story 6.7: Live Attendance Kafka, Redis & WebSocket"]
    S68["Story 6.8: Redis Dashboard Queries, Batch Lookup & Docs"]

    S61 --> S63
    S62 --> S63
    S62 --> S64
    S61 --> S65
    S63 --> S65
    S64 --> S65
    S62 --> S66
    S63 --> S66
    S64 --> S66
    S65 --> S66
    S61 --> S67
    S62 --> S67
    S63 --> S67
    S61 --> S68
    S67 --> S68
```

---

## 3. Recommended Execution Order

1. **Story 6.1** — Build the reusable `com.company.GymVerse.attendance` engine first (geofencing, check-in/check-out/auto-check-out, attendance history analytics, and `AttendanceQueryServiceImpl` replacing `AttendanceQueryStubImpl`). Verify that existing Phase 5 `tenantAdmin` tests stay green and `DashboardIntegrationTest` / `MembersSpecificationIntegrationTest` observe live attendance data.
2. **Story 6.2** — Stand up the `/api/member` unified gateway (`MemberController`, `MemberFactory`, `MemberRequest`/`MemberResponse`, `MemberContextHelper`, `MemberValidations`, `MemberMapper`, `SecurityConfig`).
3. **Story 6.3** — Wire the 4 Member attendance operations (`CHECK_IN`, `CHECK_OUT`, `AUTO_CHECK_OUT`, `FETCH_ATTENDANCE_HISTORY`) through `/api/member` calling `AttendanceTrackingService` in `/attendance`.
4. **Story 6.4** — Implement member search, friend requests (`SEND`, `ACCEPT`, `REJECT`), friend removal (`REMOVED_FRIEND`), and custom nicknames (`ADD_CUSTOM_NAME`).
5. **Story 6.5** — Implement `FriendStreakService` + wire it into check-in/check-out, plus `GET_FRIEND_REQUESTS`, `GET_MY_FRIENDS`, and `GET_FRIEND_DETAIL` (reusing `/attendance` for `inGymNow`).
6. **Story 6.6** — Implement `FETCH_CURRENT_MEMBERSHIP`, `FETCH_PLANS` (non-trial catalog), and `REQUEST_MEMBERSHIP`, run the `/api/member` E2E integration suite, update `docs/payloads.md` Section 5, and sync `antigravity/project-context.md`.
7. **Story 6.7** — Add the `AFTER_COMMIT` Kafka event pipeline, Redis Hash live store (`gymverse:live:attendance:{tenantDbName}`), `@KafkaListener`, minimal `WebSocketConfig` (`SimpMessagingTemplate.convertAndSend`, zero `@MessageMapping` controller), and `/ws/**` HTTP handshake `TENANT_ACCOUNT` JWT security + tenant subscription check.
8. **Story 6.8** — Wire `AttendanceQueryServiceImpl` to read from the Redis Hash with transparent MySQL fallback, replace the per-member `checkedInToday` loop in `FetchMembersService` with a batched query, clear resolved `// TODO [ATTENDANCE-MODULE]` markers, document WebSocket live attendance in `docs/payloads.md`, and run the full regression suite.

> **Note on Check-In/Check-Out Streak Hook Ordering:** Since Story 6.3 runs before Story 6.5, Story 6.3 can either define a clean `FriendStreakPort` (default no-op until Story 6.5 provides `FriendStreakServiceImpl`) or Story 6.5 wires `FriendStreakService` into `MemberCheckInService`, `MemberCheckOutService`, and `MemberAutoCheckOutService`. Using a thin `FriendStreakHook` interface keeps Story 6.3 immediately buildable and testable on its own!
