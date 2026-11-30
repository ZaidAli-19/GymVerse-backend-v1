---
id: "epic-phase-6-member"
title: "Phase 6: Tenant Member Module & Reusable Geofence Attendance Engine"
status: "ready-for-review"
phase: "Phase 6 / Tenant Member Operations, Reusable Attendance & Social Features"
created_at: "2026-11-30"
author: "Antigravity AI Agent"
documents_referenced:
  - "PROMPT.md"
  - "RULES.md"
  - "antigravity/project-context.md"
  - "src/main/resources/db/migration/tenant/V1__init_tenant_schema.sql"
  - "src/main/resources/db/migration/tenant/V2__phase5_tenant_admin_extensions.sql"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryPort.java"
  - "D:/projects/GymVerse-Backend/4Unknown/src/main/java/com/company/GymVerse/membersFunctionality"
---

# Epic: Phase 6 — Tenant Member Module & Reusable Geofence Attendance Engine

## 1. Executive Summary & Business Objectives

With **Phase 5 (`tenantAdmin`)** completed, the GymVerse v2 backend has full multi-tenant database provisioning, JWT authentication (`MASTER_ACCOUNT` and `TENANT_ACCOUNT`), join-request onboarding, and the 7-page Tenant Admin operational suite—including `AttendanceQueryPort` stubbed hooks across Dashboard, Members, Trainers, and Live Roster.

**Phase 6** migrates and aligns the complete **Member Module** from legacy GymVerse (`D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality`) into GymVerse v2 while **decoupling Attendance into the reusable `com.company.GymVerse.attendance` package**:

| Sub-Module | Package Ownership | Capabilities |
| :--- | :--- | :--- |
| **1. Reusable Attendance & Live Traffic Engine** | `com.company.GymVerse.attendance` *(reusable across Member, Admin, Trainer, Staff)* | Haversine geofencing (`GeoUtil`), `GymConfig` radius/timezone validation, Check-In (`PRESENT`), Manual Check-Out (`CHECKED_OUT`), Auto Check-Out (`AUTO_CHECKED_OUT`), `WEEK`/`MONTH`/`YEAR` attendance history analytics, and live `AttendanceQueryServiceImpl` replacing `AttendanceQueryStubImpl` to power all Phase 5 `// TODO [ATTENDANCE-MODULE]` hooks. |
| **2. Member Attendance Gateway** | `com.company.GymVerse.member.service.attendance` | Unified `/api/member` operations (`CHECK_IN`, `CHECK_OUT`, `AUTO_CHECK_OUT`, `FETCH_ATTENDANCE_HISTORY`) delegating attendance logic to `/attendance` and updating member-exclusive friend streaks on check-in/check-out. |
| **3. Friendship & Workout Streaks** | `com.company.GymVerse.member.service.friendship` *(Member-exclusive)* | `SEARCH_MEMBER`, `SEND_FRIEND_REQUEST`, `ACCEPT_FRIEND_REQUEST`, `REJECT_FRIEND_REQUEST`, `REMOVED_FRIEND`, `ADD_CUSTOM_NAME`, `GET_FRIEND_REQUESTS`, `GET_MY_FRIENDS`, `GET_FRIEND_DETAIL`, plus bidirectional `CustomFriend` & `FriendStreak` pair tracking. |
| **4. Member Membership Operations** | `com.company.GymVerse.member.service.membership` | `FETCH_CURRENT_MEMBERSHIP` (`TRIAL` & `PAID` status/days-left summary) and `REQUEST_MEMBERSHIP` (submit `PENDING` plan/renewal request for admin review). |

---

## 2. Core Architectural Invariants & Legacy-to-v2 Alignment Decisions

### 2.1 Non-Negotiable v2 Invariants
1. **Unified Single-Endpoint Gateway (`RULES.md` Rule 4 & `PROMPT.md`)**:
   - All 15 member operations dispatch strictly through `@PostMapping("/api/member")` in `MemberController` via `MemberFactory` (`MemberOperation`) and `MemberRequestType`.
   - Zero ad-hoc `@GetMapping`, `@PutMapping`, `@DeleteMapping`, or sub-path routes.
2. **Reusable `/attendance` Separation**:
   - Legacy GymVerse coupled `GeoUtil`, `AttendanceValidations`, `CheckInService`, `CheckOutService`, `AutoCheckOutService`, and `FetchAttendanceHistoryService` directly inside `membersFunctionality`.
   - In v2, **all geofence validation, session management, attendance history calculation, and live occupancy queries reside in `com.company.GymVerse.attendance`**.
   - `com.company.GymVerse.member.service.attendance.*` acts strictly as thin gateway orchestrators calling `/attendance` services and invoking `FriendStreakService` (so future `trainer` and `staff` modules reuse `/attendance` without pulling in `member` or `friendship`).
   - `AttendanceQueryServiceImpl` replaces `AttendanceQueryStubImpl` for `AttendanceQueryPort`, automatically lighting up Phase 5 Admin Dashboard, Live Roster, Members Summary, Members Directory, and Member Details.
3. **Subfolder Organization & Handwritten Mappers**:
   - Follow Phase 5 subfolder conventions inside `com.company.GymVerse.member`:
     ```text
     src/main/java/com/company/GymVerse/
     ├── attendance/
     │   ├── dto/            (existing 4 live DTOs + CheckInResult, CheckOutResult, AttendanceHistoryData, Daily/Weekly/MonthlyAttendanceData)
     │   ├── enums/          (AttendanceHistoryRange)
     │   ├── service/        (AttendanceQueryPort, AttendanceQueryServiceImpl, AttendanceTrackingService, AttendanceTrackingServiceImpl)
     │   ├── specifications/ (LiveAttendanceSpecification)
     │   ├── util/           (GeoUtil, AttendanceHistoryCalculator)
     │   └── validations/    (AttendanceGeofenceValidations, AttendanceGeofenceValidationsImpl)
     └── member/
         ├── controller/     (MemberController -> /api/member)
         ├── factory/        (MemberFactory, MemberOperation)
         ├── helper/         (MemberContextHelper, FriendStreakService, FriendStreakStats)
         ├── mapper/         (MemberMapper, MemberMapperImpl)
         ├── validations/    (MemberValidations, MemberValidationsImpl)
         ├── request/
         │   ├── MemberRequest.java
         │   ├── enums/      (MemberRequestType)
         │   ├── attendance/ (GeoCoordinatesRequest, FetchAttendanceHistoryRequest)
         │   ├── friendship/ (SearchMemberRequest, FriendRequestTargetRequest, CustomFriendNameRequest)
         │   └── membership/ (RequestMembershipRequest)
         ├── response/
         │   ├── MemberResponse.java
         │   ├── attendance/ (CheckInResponse, CheckOutResponse)
         │   ├── friendship/ (MemberData, FriendDto, FriendDetailDto, FriendRequestsResponse, FriendsDashboardResponse)
         │   └── membership/ (CurrentMembershipResponse)
         └── service/
             ├── attendance/ (MemberCheckInService, MemberCheckOutService, MemberAutoCheckOutService, MemberFetchAttendanceHistoryService)
             ├── friendship/ (SearchMemberService, SendFriendRequestService, AcceptFriendRequestService, RejectFriendRequestService, RemovedFriendService, UpdateCustomFriendNameService, FetchFriendRequestsService, FriendsDashboardService, FriendGymTogetherDetailService)
             └── membership/ (FetchCurrentMembershipService, RequestMembershipService)
     ```
4. **Protected Multitenancy Core & Git Policy**:
   - All 8 classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
   - **NEVER** execute `git commit` or `git push` autonomously (`RULES.md` Rule 1).

### 2.2 Explicit Legacy-to-v2 Alignment Mapping (Only Required Changes)

| Area | Legacy Behavior (`GymVerse-Backend`) | v2 Aligned Behavior (`GymVerse-Backend-v2`) | Rationale |
| :--- | :--- | :--- | :--- |
| **Controller Route** | `POST /member` | `POST /api/member` | Matches v2 gateway standard (`/api/auth`, `/api/user`, `/api/platform-admin`, `/api/tenant-admin`). |
| **JWT Subject & Principal** | `SecurityContext.getName()` held `tenant.users.id`; open without role check | `TENANT_ACCOUNT` token holds `centralUserId` (`UserAccount.id`) + `ROLE_MEMBER`; resolve `centralUserId -> TenantUser -> Member` via `MemberContextHelper` | Matches v2 multi-tenant JWT contract (`JwtFilter`, `SWITCH_TENANT`). |
| **Exception Translation** | Threw raw `IllegalArgumentException` / `RuntimeException` | Use typed `BadRequestException`, `ConflictException`, `ResourceNotFoundException`, `ForbiddenException` mapped by `GlobalExceptionHandler` | Preserves HTTP `400`/`403`/`404`/`409` JSON `ErrorResponse` consistency across v2. |
| **Attendance Entity & Status** | `LocalDateTime` timestamps; `DailyCheckInStatus.CHECKED_IN` / `CHECKED_OUT` | `Instant` timestamps (`DATETIME(6)`) + `AttendanceStatus.PRESENT` / `CHECKED_OUT` / `AUTO_CHECKED_OUT`; local dates/times formatted via `GymConfig.timeZone` | Matches existing v2 `V1__init_tenant_schema.sql` and `Attendance.java`. |
| **Check-Out Friend Streak** | `FriendStreakService.updateCheckoutsOnCheckOut` existed but was not invoked in `CheckOutService`/`AutoCheckOutService` | Invoke `friendStreakService.updateCheckoutsOnCheckOut(member.getId(), today)` on both manual and auto check-out | Ensures `togetherCheckOuts` and `lastCheckoutTogetherDate` populate accurately. |
| **Friendship Entities** | Scalar `Long` IDs (`senderMemberId`, `member1Id`, etc.) and `LocalDateTime createdAt` | JPA `@ManyToOne` `Member` associations (`senderMember`, `member1`, etc.) and `Instant createdAt` | Matches existing v2 `FriendRequest`, `CustomFriend`, `FriendStreak` entities. |
| **Re-Sending Friend Requests** | `uq_fr_sender_receiver` existed in SQL; legacy rejected any existing row | Check both directions `(sender, receiver)` and `(receiver, sender)`: block if `ACCEPTED` or `PENDING`; if previously `REJECTED`/`REMOVED` for `(sender, receiver)`, reactivate to `PENDING` (or reject cleanly without raw SQL constraint failure) | Prevents SQL `ConstraintViolationException` on `uq_fr_sender_receiver`. |
| **Request/Response Envelope** | Flat `MemberRequest` / `MemberResponse` with `requestType` | Nested DTOs inside `MemberRequest` / `MemberResponse` **plus** `@JsonAlias` on `requestType` / `memberRequestType` and identical field names (`latitude`, `longitude`, `attendanceRange`, `query`, `receiverMemberId`, `senderMemberId`, `friendMemberId`, `customName`, `planId`, `note`) | Matches v2 envelope standard (`UserRequest`, `TenantAdminRequest`) while keeping payload fields aligned with legacy. |
| **Typo Normalization** | `FECTH_CURRENT_MEMBERSHIP` | `FETCH_CURRENT_MEMBERSHIP` with `@JsonAlias("FECTH_CURRENT_MEMBERSHIP")` (and `REMOVED_FRIEND` kept as canonical enum with `@JsonAlias("REMOVE_FRIEND")`) | Fixes typo cleanly while keeping backward payload compatibility. |
| **Trial Classification** | Only checked `member.getType() == MemberType.TRIAL` | Support both `member.getType() == MemberType.TRIAL` (`trialEndDate`) **and** v2 `MemberMembership.isTrial()` / `MembershipPlan.isTrial()` | Aligns with Phase 5 `MembershipCalculationHelper` dual trial semantics. |

---

## 3. Database Schema Status

All required tables and columns are **already present** in `V1__init_tenant_schema.sql` and `V2__phase5_tenant_admin_extensions.sql`:
- `gym_config` (`latitude`, `longitude`, `radius`, `time_zone`, `opening_time`, `closing_time`, `auto_checkout_time`)
- `attendance` (`id`, `member_id`, `date`, `check_in_time`, `check_out_time`, `auto_checked_out`, `status`, `idx_att_member_date`)
- `members` (`user_id`, `trainer_id`, `join_date`, `gym_id`, `type`, `trial_end_date`, `specialization`)
- `member_memberships` & `membership_plans` & `membership_requests`
- `friend_requests` (`uq_fr_sender_receiver`), `custom_friends` (`uq_cf_pair`), `friend_streaks` (`uq_fs_members`)

No new Flyway migration is required for Phase 6 unless a targeted index optimization is later desired.

---

## 4. Approved Story Breakdown (Stories 6.1 – 6.6)

| Story ID | Story Title | Scope & Core Deliverables |
| :--- | :--- | :--- |
| **Story 6.1** | **Reusable Attendance Engine (`com.company.GymVerse.attendance`), Geofencing & Live Query Port** | `GeoUtil`, `AttendanceHistoryRange`, `AttendanceHistoryCalculator`, `AttendanceGeofenceValidations`, `AttendanceTrackingService`, `AttendanceQueryServiceImpl` (replaces `AttendanceQueryStubImpl`), `LiveAttendanceSpecification`, repository query methods, unit + MySQL integration tests proving Phase 5 `tenantAdmin` live hooks work end-to-end. |
| **Story 6.2** | **Member Module Gateway Core (`/api/member`), Security & Member Context Infrastructure** | `MemberController` (`/api/member`), `MemberFactory`, `MemberOperation`, `MemberRequestType` (15 operations), `MemberRequest`, `MemberResponse`, `MemberMapper` + `MemberMapperImpl`, `MemberContextHelper`, `MemberValidations` + `MemberValidationsImpl`, `SecurityConfig` update, gateway unit/integration tests. |
| **Story 6.3** | **Member Attendance Gateway Operations (`CHECK_IN`, `CHECK_OUT`, `AUTO_CHECK_OUT`, `FETCH_ATTENDANCE_HISTORY`)** | Thin member gateway services in `member/service/attendance/*` delegating to `/attendance` + invoking `FriendStreakService` on check-in and check-out, attendance request/response DTOs, unit + MySQL integration tests. |
| **Story 6.4** | **Friendship Lifecycle: Member Search, Friend Requests & Custom Nicknames** | `SEARCH_MEMBER`, `SEND_FRIEND_REQUEST`, `ACCEPT_FRIEND_REQUEST`, `REJECT_FRIEND_REQUEST`, `REMOVED_FRIEND`, `ADD_CUSTOM_NAME` in `member/service/friendship/*`, repository query additions, unit + MySQL integration tests. |
| **Story 6.5** | **Friends Dashboard, Friend Gym-Together Detail & Friend Streak Engine** | `FriendStreakService` + `FriendStreakStats` in `member/helper/`, `GET_FRIEND_REQUESTS`, `GET_MY_FRIENDS`, `GET_FRIEND_DETAIL`, `inGymNow` live lookup via reusable `/attendance`, unit + MySQL integration tests. |
| **Story 6.6** | **Member Membership Operations (`FETCH_CURRENT_MEMBERSHIP`, `REQUEST_MEMBERSHIP`, `FETCH_PLANS`), E2E `/api/member` Suite & `docs/payloads.md`** | `FetchCurrentMembershipService`, `MemberFetchPlansService`, `RequestMembershipService`, `MembershipRequestRepository` enum alignment, full `/api/member` controller integration test, `docs/payloads.md` Section 5 (`5.1`–`5.16`), and `project-context.md` update. |
| **Story 6.7** | **Live Attendance Kafka Pipeline, Redis Hash Store & Protected WebSocket Broadcast** | `LiveAttendanceEvent`, `AFTER_COMMIT` publisher in `AttendanceTrackingServiceImpl`, `LiveAttendanceCacheService` (Redis Hash `HSET`/`HDEL`/`HLEN`), `LiveAttendanceEventListener` (`@KafkaListener` -> Redis -> `SimpMessagingTemplate.convertAndSend`), `WebSocketConfig`, `/ws` HTTP handshake JWT protection + tenant `SUBSCRIBE` guard. |
| **Story 6.8** | **Redis-Backed Live Dashboard & Roster Queries, Batch Lookup & API Docs** | Hybrid Redis + MySQL fallback in `AttendanceQueryServiceImpl` powering Dashboard/Roster/Members/Friends, batched `checkedInToday` query replacing `N+1` loop in `FetchMembersService`, stale `TODO [ATTENDANCE-MODULE]` cleanup, WebSocket contract in `docs/payloads.md`, and full test suite verification. |
