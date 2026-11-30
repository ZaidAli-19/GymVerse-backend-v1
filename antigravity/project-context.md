# GymVerse Backend v2 — Project Context & Execution Memory

> **Living Context File:** This document maintains the current status, architectural standards, progress tracking, and next actionable steps for the `GymVerse-Backend-v2` repository. It is maintained and referenced by AI engineering assistants to ensure seamless continuity across sessions.

---

## 1. Quick Status Card

| Metric | Current State |
| :--- | :--- |
| **Project Name** | `GymVerse-Backend-v2` |
| **Repository Root** | `D:\projects\GymVerse-Backend-v2` |
| **Current Git Branch** | `GymVerse/dev` |
| **Latest Git Commit** | `5b91d1b` (`6.8`), plus local uncommitted `gymCode` WebSocket routing & docs updates |
| **Current Project Phase** | **Phase 6: Tenant Member Module & Reusable Geofence Attendance Engine [✅ 100% COMPLETED]** |
| **Current Phase Stage** | **Phase 6 Completed (Stories 6.1–6.8 + Free-Trial Guards + `FETCH_PLANS` + `/topic/live-attendance/{gymCode}`); Next Up: Admin Membership Request Review Planning** |
| **Last Completed Story** | **Story 6.8: Redis-Backed Live Dashboard & Roster Queries, Batch Lookup & API Docs (`5.17`)** |
| **Immediate Next Phase / Story** | **Tenant Admin `MembershipRequest` Review Suite (`FETCH_MEMBERSHIP_REQUESTS`, `APPROVE_MEMBERSHIP_REQUEST`, `REJECT_MEMBERSHIP_REQUEST`) -> then Phase 7 (`TRAINER-MODULE`)** |
| **Test Suite Health** | **Full Repository Suite (Phases 1–6): 326/326 Passing (0 Failures, 0 Errors, 0 Skipped)** |
| **Protected Code Status** | All 8 classes in `com.company.GymVerse.multitanancy` remain 100% byte-for-byte untouched |

---

## 2. Executive Summary & System Architecture

### 2.1 Project Purpose
`GymVerse-Backend-v2` is a multi-tenant SaaS backend platform for fitness clubs and gym management. The platform supports:
1. **Platform Administration (Super Admin)**: Plan catalog management, tenant directory & oversight, platform-level configurations, and centralized routing.
2. **Multi-Tenant Operations**: Isolated tenant databases per gym franchise/center for data privacy, compliance, and scalable tenant isolation.
3. **Tenant Administration & Member Operations**: Gym-specific operations (staff management, member subscriptions, class scheduling, attendance, billing).

### 2.2 Core Architectural Invariants (Non-Negotiable)

1. **Strict Git Commit & Push Policy (`RULES.md` Rule 1)**:
   - **NEVER** run `git commit` or `git push` autonomously.
   - Git commits and pushes must **ONLY** be executed when the user explicitly commands it in chat.
   - All changes must remain unstaged or staged locally for review.

2. **Unified Single-Endpoint Controller Gateway (`RULES.md` Rule 4 & `PROMPT.md`)**:
   - Every feature module controller must expose **strictly ONE unified endpoint**: `@PostMapping("/api/<module-route>")` (e.g., `@PostMapping("/api/platform-admin")`).
   - **All operations without exception**—both write mutations (`CREATE`, `UPDATE`, `DELETE`) and read queries (`FETCH_ALL`, `FETCH_BY_ID`, `SEARCH`)—must route through this single `POST` endpoint using the `<Module>RequestType` discriminator enum.
   - **NEVER** add ad-hoc controller endpoints, HTTP GET endpoints, or sub-path routes (e.g., no `@GetMapping`, `@PutMapping`, `@DeleteMapping`, or `@PostMapping("/sub-path")`).

3. **Module-Level Factory Pattern**:
   - One factory per module (`PlatformAdminFactory`) dispatching to concrete operation beans implementing `PlatformAdminFactoryOperation`.
   - Shared `<Module>Request` and `<Module>Response` with nested DTOs for operation-specific payloads.
   - Strictly no operation-specific factories, no generic `<T, R>` registries, and no unchecked casts.

4. **Multi-Tenancy Isolation & Protected Classes**:
   - Central database (`GymVerse`) manages platform-level records: `gym_tenants`, `saas_subscription_plans`, `platform_admin`.
   - Tenant databases (`gymverse_tenant_<gym_code>`) manage tenant-scoped data.
   - All 8 protected classes in `com.company.GymVerse.multitanancy` must remain 100% untouched:
     - `TenantContext`, `TenantDataSourceConfig`, `TenantRoutingDataSource`, `TenantConnectionProvider`, `CurrentTenantIdentifierResolverImpl`, `MultiTenantConstants`, `TenantDatabaseMigrationService`, `TenantResolutionFilter`.

5. **Transaction Management & Routing Invariant**:
   - Platform Admin operations run exclusively on `centralTransactionManager` (read-only where applicable).
   - Platform Admin services must **never** query tenant databases or touch `TenantContext`.

6. **Handwritten Mappers & Dedicated Validations**:
   - All mappers use handwritten implementations (`XxxMapper` interface + `XxxMapperImpl`). No MapStruct or reflection libraries.
   - Domain validations and authorization checks reside in dedicated validation components (`XxxValidations` + `XxxValidationsImpl`).

7. **Documentation & Task Logging Standards**:
   - Dedicated task log in `antigravity/<task-descriptive-name>.md` for every task completed.
   - Maintain API payload specifications in `docs/payloads.md` with 13 mandatory contract fields and cURL examples.

---

## 3. Phased Roadmap & Progress Tracking

```
┌────────────────────────────────────────────────────────────────────────┐
│ PHASE 1: DATABASE SCHEMA & MULTI-TENANCY BASELINE [✅ 100% COMPLETED]  │
│ - Story 1.1: DB Configuration & Test Environment Profiles              │
│ - Story 1.2: Central Database Flyway Migration (V1 init schema)        │
│ - Story 1.3: Central JPA Entities & Repositories                       │
│ - Story 1.4: Tenant Database Flyway Migration (V1 init tenant schema)  │
│ - Story 1.5: Tenant JPA Entities & Multi-tenant Routing Engine         │
│ - Story 1.6: Multitenancy Bridge Integration & Tenant Routing Checks   │
│ - Story 1.7: Comprehensive Integration Test Suite                      │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│ PHASE 2: PLATFORM ADMIN MODULE [✅ 100% COMPLETED]                     │
│ - Story PA-1: Platform Administrator Provisioning (platformAdminSeed)  │ [✅ DONE]
│ - Story PA-2: SaaS Subscription Plan Creation (CREATE_SAAS_PLAN)       │ [✅ DONE]
│ - Story PA-3: SaaS Subscription Plans Catalog (FETCH_ALL_SAAS_PLANS)   │ [✅ DONE]
│ - Story PA-4: Single SaaS Plan Retrieval (FETCH_SAAS_PLAN_BY_ID)       │ [✅ DONE]
│ - Story PA-5: Plan Availability Management (UPDATE_PLAN_AVAILABILITY)  │ [✅ DONE]
│ - Story PA-6: Gym Tenants Directory (FETCH_ALL_GYM_TENANTS)            │ [✅ DONE]
│ - Story PA-7: Request DTO Consolidation & Pagination Standardization   │ [✅ DONE]
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│ PHASE 3: CORE SECURITY & MASTER DB AUTHENTICATION [✅ 100% COMPLETED]   │
│ - Security Baseline: JWT Util, Filter Chain, Security Dependencies     │ [✅ DONE]
│ - Top-Layer Master User Lifecycle (Central DB):                        │
│   • Signup: Full Name, Email, Phone -> Email OTP -> Password Creation   │ [✅ DONE]
│   • Login: Dual mode (Email + Password OR Email OTP)                   │ [✅ DONE]
│   • Password Recovery: Forgot Password via Email OTP                   │ [✅ DONE]
│ - Unified Single-Endpoint Controller Gateway (/api/auth) & API Docs    │ [✅ DONE]
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│ PHASE 4: TENANT ONBOARDING, PROVISIONING & RBAC [✅ 100% COMPLETED]    │
│ - Gym Tenant Database Auto-Provisioning & Dynamic Flyway Migration     │ [✅ DONE]
│ - Tenant Association & Directory (Fetch My Tenants, Switch Tenant)     │ [✅ DONE]
│ - Scoped RBAC across Platform Admin, Central User & Tenant Admin Gateways│ [✅ DONE]
│ - Subscription Insights & Entitlements Management (/api/tenant-admin)   │ [✅ DONE]
│ - Default SaaS Trial Plan Seeding & Self-Bootstrapping Engine          │ [✅ DONE]
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│ PHASE 5: IN-GYM TENANT ADMINISTRATION MODULE [✅ 100% COMPLETED]       │
│ - Story 5.1: Schema V2, AttendanceQueryPort & Subfolder Infrastructure │ [✅ DONE]
│ - Story 5.2: Plans Management Suite                                    │ [✅ DONE]
│ - Story 5.3: Join Requests Review & Approval Workflow                  │ [✅ DONE]
│ - Story 5.4: Members Directory, Mini-Dashboard & Member Details View   │ [✅ DONE]
│ - Story 5.5: Trainers & Staff Summary & Address Book                   │ [✅ DONE]
│ - Story 5.6: Finance Analytics Suite & Expense Ledger                  │ [✅ DONE]
│ - Story 5.7: Admin Dashboard, Live Roster Gateway & API Docs (4.1-4.19)│ [✅ DONE]
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│ PHASE 6: MEMBER MODULE & REUSABLE ATTENDANCE ENGINE [✅ 100% COMPLETED]│
│ - Story 6.1: Reusable /attendance Engine & Live AttendanceQueryPort    │ [✅ DONE]
│ - Story 6.2: /api/member Gateway Core, Security & MemberContextHelper  │ [✅ DONE]
│ - Story 6.3: Member Attendance Ops (Check-In/Out/Auto/History)         │ [✅ DONE]
│ - Story 6.4: Friendship Lifecycle (Search/Requests/Remove/Nickname)    │ [✅ DONE]
│ - Story 6.5: Friends Dashboard, Gym-Together Detail & Streak Engine    │ [✅ DONE]
│ - Story 6.6: Membership Ops, Plan Catalog (`FETCH_PLANS`), E2E & Docs  │ [✅ DONE]
│ - Story 6.7: Live Attendance Kafka, Redis Hash & Protected /ws Push    │ [✅ DONE]
│ - Story 6.8: Redis Live Dashboard/Roster Wiring, Batch Lookup & Docs   │ [✅ DONE]
└────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Phase Story Breakdown & Implementation Roadmap

### 4.1 Phase 3 Story Status (Completed)
| Story ID | Description | Core Artifacts | Status |
| :--- | :--- | :--- | :--- |
| **Story 3.1** | Security Baseline Configuration, Password Hashing & CustomUserDetailsService | `SecurityConfig.java`, `CustomUserDetailsService.java` | ✅ Completed |
| **Story 3.2** | Modernized JJWT Token Engine (JwtUtil & JwtFilter with MASTER_ACCOUNT Token Typing) | `JwtUtil.java`, `JwtFilter.java` | ✅ Completed |
| **Story 3.3** | Kafka Asynchronous Email Pipeline & JavaMailSender Integration | `OtpEmailEvent.java`, `OtpEmailListener.java`, `EmailServiceImpl.java` | ✅ Completed |
| **Story 3.4** | Enterprise Redis OtpService with Rate Limiting & Cooldown Engine | `OtpConfigProperties.java`, `OtpService.java`, `OtpServiceImpl.java` | ✅ Completed |
| **Story 3.5** | Master User 3-Step Signup Lifecycle (SIGNUP_INITIATE, SIGNUP_VERIFY, SIGNUP_COMPLETE) | `SignupInitiateService`, `SignupVerifyService`, `SignupCompleteService`, `AuthValidations` | ✅ Completed |
| **Story 3.6** | Dual-Mode Master Authentication Engine (LOGIN_PASSWORD, LOGIN_OTP_INITIATE, LOGIN_OTP_VERIFY, REFRESH_TOKEN) | `LoginPasswordService`, `LoginOtpInitiateService`, `LoginOtpVerifyService`, `RefreshTokenService` | ✅ Completed |
| **Story 3.7** | Master User Password Recovery Lifecycle (FORGOT_PASSWORD_INITIATE, FORGOT_PASSWORD_VERIFY, FORGOT_PASSWORD_RESET) | `ForgotPasswordInitiateService`, `ForgotPasswordVerifyService`, `ForgotPasswordResetService` | ✅ Completed |
| **Story 3.8** | Unified Controller Gateway Integration (/api/auth), Exception Translation & API Payload Docs | `AuthController.java`, `AuthMapper.java`, `AuthMapperImpl.java`, `AuthUnifiedGatewayIntegrationTest.java`, `docs/payloads.md` | ✅ Completed |

### 4.2 Phase 4 Story Status (Extended)
| Story ID | Description | Core Artifacts | Status |
| :--- | :--- | :--- | :--- |
| **Story 4.1** | SaaS Trial Engine Configuration & Properties | `TenantConfigProperties.java`, `SubscriptionDateUtil.java`, `application.yaml` | ✅ Completed |
| **Story 4.2** | Tenant-Scoped JWT Engine & Security Context Resolution | `JwtUtil.java`, `JwtFilter.java`, `TenantTokenClaims.java` | ✅ Completed |
| **Story 4.3** | Dynamic Tenant Provisioning & Schema Migration Service | `TenantProvisioningService.java`, `TenantProvisioningCommand.java`, `TenantProvisioningResult.java`, compensation rollback | ✅ Completed |
| **Story 4.4** | Gym Registration Gateway (REGISTER_GYM) | `RegisterGymService.java`, `TenantProvisioningService.java`, platform guard | ✅ Superseded by 4.4R |
| **Story 4.4R** | Central User Module Gateway Architecture & Onboarding Refactoring | `UserController.java` (`/api/user`), `UserFactory.java`, `UserValidations.java`, `RegisterGymService.java` | ✅ Completed |
| **Story 4.5** | User Tenants Directory & Token Exchange Gateway | `FetchMyTenantsService.java` (`/api/user`), `SwitchTenantService.java` (`/api/auth`), `AuthMapper`, `UserMapper` | ✅ Completed |
| **Story 4.6** | Subscription Insights & Entitlements Management | `TenantAdminController.java` (`/api/tenant-admin`), `FetchTenantSubscriptionService.java`, `TenantAdminMapper` | ✅ Completed |
| **Story 4.7** | Default SaaS Trial Plan Seeding & Self-Bootstrapping Engine | `DefaultSaasPlanSeeder.java`, `TenantConfigProperties.java`, `TenantProvisioningService.java` | ✅ Completed |
| **Story 4.8** | Member Gym Discovery Gateway (FETCH_GYM_BY_CODE) | `FetchGymByCodeService.java` (`/api/user`), `UserHelper`, `UserValidations`, `docs/payloads.md` | ✅ Completed |
| **Story 4.9** | Member Join Request Gateway (SUBMIT_JOIN_REQUEST) | `SubmitJoinRequestService.java` (`/api/user`), `TenantRoutingBridge`, `join_requests`, `docs/payloads.md` | ✅ Completed |

### 4.3 Phase 5 Story Status (Tenant Admin Module)
| Story ID | Description | Core Artifacts | Status |
| :--- | :--- | :--- | :--- |
| **Story 5.1** | Phase 5 Schema (`V2`), Reusable Attendance Port & Subfolder Core Infrastructure | `V2__phase5_tenant_admin_extensions.sql`, `PlanTier`, `GymFacility`, `Trainer`, `AttendanceQueryPort`, `PlanTheme`, `helper/`, `subscription/` subfolder refactor | ✅ Completed |
| **Story 5.2** | Plans Management Suite | `service/plans/`, `MembershipPlanSpecification`, `PlanHelper`, `CREATE_PLAN`, `FETCH_PLANS`, `FETCH_PLANS_SUMMARY`, `FETCH_PLAN_FILTER_OPTIONS`, `UPDATE_PLAN_AVAILABILITY` | ✅ Completed |
| **Story 5.3** | Join Requests Review & Approval Workflow | `service/members/`, `JoinRequestSpecification`, `JoinRequestHelper`, `FETCH_JOIN_REQUESTS`, `APPROVE_JOIN_REQUEST`, `REJECT_JOIN_REQUEST` | ✅ Completed |
| **Story 5.4** | Members Directory, Mini-Dashboard & Member Details View | `service/members/`, `MemberSpecification`, `FETCH_MEMBERS_SUMMARY`, `FETCH_MEMBERS`, `FETCH_MEMBER_DETAILS`, `docs/payloads.md` | ✅ Completed |
| **Story 5.5** | Trainers & Staff Summary & Address Book | `service/trainers/`, `TrainerSpecification`, `FETCH_TRAINERS_SUMMARY`, `FETCH_TRAINERS`, `docs/payloads.md` | ✅ Completed |
| **Story 5.6** | Finance Analytics Suite & Expense Ledger | `service/finance/`, `ExpenseSpecification`, `FETCH_FINANCE_OVERVIEW`, `FETCH_EXPENSE_TRANSACTIONS`, `CREATE_EXPENSE`, `docs/payloads.md` | ✅ Completed |
| **Story 5.7** | Admin Dashboard, Live Roster Gateway & API Docs | `service/dashboard/`, `service/liveRoster/`, `FETCH_ADMIN_DASHBOARD`, `FETCH_LIVE_ROSTER`, `docs/payloads.md` (`4.1`–`4.19`) | ✅ Completed |

### 4.4 Phase 6 Story Status (Member Module & Reusable Attendance)
| Story ID | Description | Core Artifacts | Status |
| :--- | :--- | :--- | :--- |
| **Story 6.1** | Reusable Attendance Engine, Geofencing & Live Query Port | `AttendanceTrackingServiceImpl`, `AttendanceQueryServiceImpl`, `AttendanceGeofenceValidationsImpl`, `AttendanceHistoryCalculator`, `AttendanceRepository` | ✅ Completed |
| **Story 6.2** | Member Module Gateway Core (`/api/member`), Security & Context | `MemberController`, `MemberFactory`, `MemberContextHelper`, `MemberValidations`, `SecurityConfig` | ✅ Completed |
| **Story 6.3** | Member Attendance Gateway Operations | `member/service/attendance/*`, `FriendStreakHook` | ✅ Completed |
| **Story 6.4** | Friendship Lifecycle: Search, Requests & Nicknames | `member/service/friendship/*`, `MemberRepository`, `FriendRequestRepository`, `CustomFriendRepository` | ✅ Completed |
| **Story 6.5** | Friends Dashboard, Detail & Friend Streak Engine | `FriendStreakService`, `GET_FRIEND_REQUESTS`, `GET_MY_FRIENDS`, `GET_FRIEND_DETAIL` | ✅ Completed |
| **Story 6.6** | Member Membership Ops (`FETCH_CURRENT_MEMBERSHIP`, `REQUEST_MEMBERSHIP`, `FETCH_PLANS`), E2E Suite & `docs/payloads.md` | `FetchCurrentMembershipService`, `MemberFetchPlansService`, `RequestMembershipService`, `MemberUnifiedGatewayIntegrationTest`, `docs/payloads.md` (`5.1`–`5.16`) | ✅ Completed |
| **Story 6.7** | Live Attendance Kafka Pipeline, Redis Hash Store & Protected WebSocket Broadcast | `LiveAttendanceEvent`, `LiveAttendanceCacheService`, `LiveAttendanceEventListener`, minimal `WebSocketConfig` (`/ws` handshake-only `TENANT_ACCOUNT` JWT, `/topic/live-attendance/{gymCode}`) | ✅ Completed |
| **Story 6.8** | Redis-Backed Live Dashboard & Roster Queries, Batch Lookup & API Docs | `AttendanceQueryServiceImpl` Redis+MySQL hybrid, `FetchMembersService` batch `checkedInToday`, `TODO [ATTENDANCE-MODULE]` cleanup, `docs/payloads.md` (`5.17`) | ✅ Completed |

---

## 5. Scope & Target Artifacts for Immediate Next Work: Admin Membership Request Review & Phase 7 Kickoff

- **Active Stage:** `Phase 6 Completed & Verified on GymVerse/dev (Commit 5b91d1b + local gymCode WS routing refactor, 326/326 Full Suite Passing)`
- **Working Tree Status:** Uncommitted local changes update WebSocket forwarding to `/topic/live-attendance/{gymCode}` (`LiveAttendanceEvent`, `LiveAttendanceBroadcast`, `AttendanceTrackingServiceImpl`, `LiveAttendanceTransactionalRelay`, `LiveAttendanceEventListener`, `LiveAttendancePipelineTest`, `WebSocketHandshakeSecurityIntegrationTest`, `docs/payloads.md`, `antigravity/story-6.7-live-attendance-kafka-redis-websocket.md`).
- **Immediate Planned Next Feature (`tenantAdmin` Membership Request Review Workflow):**
  - Members already submit `MembershipRequest(status = PENDING)` via `REQUEST_MEMBERSHIP` (`5.15`) after browsing active non-trial plans via `FETCH_PLANS` (`5.16`).
  - Pending `POST /api/tenant-admin` operations to plan/implement next:
    1. `FETCH_MEMBERSHIP_REQUESTS` — paginated, sorted, filtered (`ALL` / `PENDING` / `APPROVED` / `REJECTED`, `search`).
    2. `APPROVE_MEMBERSHIP_REQUEST` — admin verifies payment (`paymentStatus`: `PAID` | `PARTIALLY_PAID`, `paidAmount`, `paymentMode`: `CASH` | `ONLINE`, `transactionReference`) + acceptance `adminNotes`; updates `MembershipRequest` -> `APPROVED`, deactivates prior active `MemberMembership`, creates new active `MemberMembership` + `Revenue` (`RENEWAL` / `NEW_MEMBERSHIP`), and upgrades `MemberType.TRIAL` -> `MemberType.REGULAR` (clearing `trialEndDate`).
    3. `REJECT_MEMBERSHIP_REQUEST` — updates `PENDING` request -> `REJECTED` with `adminNotes` + audit metadata.
  - **Open Design Questions to Confirm on Resume:**
    1. Should acceptance `adminNotes` be strictly required (`non-blank`) or optional on approval/rejection?
    2. On approval of an active member's upgrade/renewal, should the new plan start `today` (deactivating remaining days of old plan) or stack onto unexpired days?
    3. Should `member` also get `FETCH_MY_MEMBERSHIP_REQUESTS` on `/api/member`?
- **Subsequent Phase 7 Integration Hooks (`TRAINER-MODULE`):**
  - `AttendanceQueryServiceImpl.getTrainerAttendanceSummary()` and `FetchTrainersSummaryService` retain `// TODO [TRAINER-MODULE]` ready for Trainer attendance tracking.
  - Reusable `AttendanceTrackingService` & `AttendanceGeofenceValidations` in `com.company.GymVerse.attendance` are ready for Trainer/Staff check-in reuse without touching `member/` or `friendship`.
- **Verification Environment Tip:** Running `SpringBootTest` suites on Java 23 inside the sandbox uses `-DargLine="-javaagent:C:\Users\ASUS\.m2\repository\net\bytebuddy\byte-buddy-agent\1.14.19\byte-buddy-agent-1.14.19.jar"` to avoid dynamic agent self-attach hangs.
- **Invariants:**
  - Multi-tenancy core untouched (8 protected classes); no autonomous git commit/push (`RULES.md` Rule 1).

---

## 6. Context Maintenance Protocol for AI Assistants

Whenever completing or transitioning tasks, the AI assistant must:
1. **Update Section 1 (Quick Status Card)**:
   - Advance the current phase/stage, last completed story, and immediate next story.
   - Update test pass count and git commit hash if changes were committed upon user request.
2. **Update Section 4 (Phase Story Breakdown)**:
   - Mark completed stories as `✅ Completed` with brief summary of verified artifacts.
3. **Log Completed Work in `antigravity/`**:
   - Write a dedicated task log file `antigravity/<story-name>.md` detailing changes, architectural decisions, and verification proofs.
4. **Update `docs/payloads.md`**:
   - Ensure all affected endpoints have updated request/response contracts and valid cURL snippets.
5. **Report to User**:
   - Summarize changes concisely, cite verification output, and present clear next steps without executing unauthorized git commits or pushes.
