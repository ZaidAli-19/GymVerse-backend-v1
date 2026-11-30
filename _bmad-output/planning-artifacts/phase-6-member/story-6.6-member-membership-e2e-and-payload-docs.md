---
id: "story-6.6"
epic_id: "epic-phase-6-member"
title: "Member Membership Operations (FETCH_CURRENT_MEMBERSHIP, REQUEST_MEMBERSHIP), E2E /api/member Suite & docs/payloads.md"
status: "ready-for-review"
type: "feature"
created_at: "2026-11-30"
dependencies:
  - "story-6.2"
  - "story-6.3"
  - "story-6.4"
  - "story-6.5"
files_to_modify:
  - "src/main/java/com/company/GymVerse/repositories/tenant/MembershipRequestRepository.java"
  - "src/main/java/com/company/GymVerse/member/request/MemberRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/MemberResponse.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapper.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapperImpl.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidations.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidationsImpl.java"
  - "docs/payloads.md"
  - "antigravity/project-context.md"
files_to_create:
  - "src/main/java/com/company/GymVerse/member/request/membership/RequestMembershipRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/membership/CurrentMembershipResponse.java"
  - "src/main/java/com/company/GymVerse/member/service/membership/FetchCurrentMembershipService.java"
  - "src/main/java/com/company/GymVerse/member/service/membership/RequestMembershipService.java"
  - "src/test/java/com/company/GymVerse/member/service/membership/MemberMembershipServiceTest.java"
  - "src/test/java/com/company/GymVerse/member/MemberUnifiedGatewayIntegrationTest.java"
---

# Story 6.6: Member Membership Operations (`FETCH_CURRENT_MEMBERSHIP`, `REQUEST_MEMBERSHIP`), E2E `/api/member` Suite & `docs/payloads.md`

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **API Documentation Standard**: Document all 15 `/api/member` operations (`5.1`–`5.15`) in [`docs/payloads.md`](file:///D:/projects/GymVerse-Backend-v2/docs/payloads.md) with all 13 mandatory contract fields and working cURL examples, and update [`antigravity/project-context.md`](file:///D:/projects/GymVerse-Backend-v2/antigravity/project-context.md).

---

## 1. User Story

**As a** gym member,  
**I want** to inspect my current trial or paid membership status/countdown and submit a request for a membership plan or renewal,  
**So that** I can track my membership expiry and request plan upgrades/renewals seamlessly.

---

## 2. Legacy Reference & v2 Alignment

Inspect legacy implementations at:
- `D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality\factoryServices\memberships\{FetchCurrentMemberShipCatalog,RequestMembershipService}.java`

### Required v2 Alignments
1. **`FETCH_CURRENT_MEMBERSHIP` (`FetchCurrentMembershipService`)**:
   - Accept both `FETCH_CURRENT_MEMBERSHIP` and legacy `FECTH_CURRENT_MEMBERSHIP` via `@JsonAlias` on `MemberRequestType`.
   - **Trial Handling (Dual Semantics aligned with Phase 5):**
     - If `member.getType() == MemberType.TRIAL` and `member.getTrialEndDate() != null`:
       - `type = "TRIAL"`, `title = "Trial Access"`, `daysLeft = Math.max(ChronoUnit.DAYS.between(today, trialEndDate), 0)`, `totalDays = Math.max(ChronoUnit.DAYS.between(joinDate, trialEndDate), 0)`, `expired = ChronoUnit.DAYS.between(today, trialEndDate) <= 0` *(matching legacy `daysLeft <= 0`)* — OR if an active trial `MemberMembership` also exists, derive from the active `MemberMembership` when `trialEndDate` is null.
     - Otherwise query `MemberMembershipRepository` for active membership covering `today` (or latest `MemberMembership`):
       - If no membership exists at all -> throw `ResourceNotFoundException("No active membership found")`.
       - If `membership.isTrial()` or `(membership.getPlan() != null && membership.getPlan().isTrial())`: `type = "TRIAL"`, else `type = "PAID"`.
       - `title = membership.getPlan().getName()`, `daysLeft = Math.max(ChronoUnit.DAYS.between(today, membership.getEndDate()), 0)`, `totalDays = (long) membership.getPlan().getDurationDays()`, `expired = ChronoUnit.DAYS.between(today, membership.getEndDate()) <= 0` (or `!membership.isActive()`).
   - Returns `CurrentMembershipResponse` (`type`, `title`, `daysLeft`, `totalDays`, `expired`) + `message = "Current membership fetched successfully"`.
2. **`REQUEST_MEMBERSHIP` (`RequestMembershipService`)**:
   - Input: `planId` (Long, required), `note` (String, optional).
   - Validate `MembershipPlan` exists (and is `active == true`; throw `ResourceNotFoundException` if missing, `BadRequestException` if inactive).
   - Fix [`MembershipRequestRepository.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/repositories/tenant/MembershipRequestRepository.java):
     - Add `Optional<MembershipRequest> findByUserIdAndPlanIdAndStatus(Long userId, Long planId, MembershipRequestStatus status);`
     - Change `findByStatus(String status)` -> `findByStatus(MembershipRequestStatus status)` to match the entity's `@Enumerated(EnumType.STRING)` field.
   - Check duplicate `PENDING` request for `(member.getUser().getId(), plan.getId(), MembershipRequestStatus.PENDING)` -> throw `ConflictException("You already have a pending request for this plan")`.
   - Persist `MembershipRequest` (`user = member.getUser()`, `plan`, `status = PENDING`, `requestDate = Instant.now()`, `memberNotes = note`).
   - Returns `message = "Membership request submitted successfully"`.

---

## 3. End-to-End Integration Suite & Documentation

1. **`MemberUnifiedGatewayIntegrationTest`**:
   - Full `@SpringBootTest` + `@AutoConfigureMockMvc` (or controller + real tenant MySQL DB via `TenantRoutingBridge` + `TenantFlywayService`) exercising `POST /api/member` with a real `TENANT_ACCOUNT` (`ROLE_MEMBER`) JWT across:
     - All 4 Attendance operations (`CHECK_IN`, `CHECK_OUT`, `AUTO_CHECK_OUT`, `FETCH_ATTENDANCE_HISTORY`)
     - All 9 Friendship operations (`SEARCH_MEMBER`, `SEND_FRIEND_REQUEST`, `GET_FRIEND_REQUESTS`, `ACCEPT_FRIEND_REQUEST`, `REJECT_FRIEND_REQUEST`, `ADD_CUSTOM_NAME`, `GET_MY_FRIENDS` with live `inGymNow` + streaks, `GET_FRIEND_DETAIL`, `REMOVED_FRIEND`)
     - Both Membership operations (`FETCH_CURRENT_MEMBERSHIP` including legacy `FECTH_CURRENT_MEMBERSHIP` alias, `REQUEST_MEMBERSHIP`)
     - Auth/RBAC guards (`401` unauthenticated, `403` for `MASTER_ACCOUNT` or `ROLE_TENANT_ADMIN`)
2. **Documentation Updates**:
   - Add **Section 5: Member Gateway (`POST /api/member`)** to [`docs/payloads.md`](file:///D:/projects/GymVerse-Backend-v2/docs/payloads.md) with Quick Navigation Index row + operations `5.1`–`5.15`.
   - Sync [`antigravity/project-context.md`](file:///D:/projects/GymVerse-Backend-v2/antigravity/project-context.md) marking Phase 6 completed.

---

## 4. Acceptance Criteria

1. `FETCH_CURRENT_MEMBERSHIP` handles `TRIAL` (both `MemberType.TRIAL` and `isTrial` plan/membership) and `PAID` memberships accurately, and accepts both `FETCH_CURRENT_MEMBERSHIP` and legacy `FECTH_CURRENT_MEMBERSHIP`.
2. `REQUEST_MEMBERSHIP` enforces active plan checks, prevents duplicate `PENDING` requests with `409 Conflict`, and persists `MembershipRequest`.
3. `MemberUnifiedGatewayIntegrationTest` passes end-to-end against MySQL covering all 15 operations.
4. Full test suite (Phase 1–6) passes with zero regressions, `docs/payloads.md` covers `5.1`–`5.15`, and `project-context.md` is updated.
