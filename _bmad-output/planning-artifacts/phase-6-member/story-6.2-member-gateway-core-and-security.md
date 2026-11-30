---
id: "story-6.2"
epic_id: "epic-phase-6-member"
title: "Member Module Gateway Core (/api/member), Security & Member Context Infrastructure"
status: "ready-for-review"
type: "foundation"
created_at: "2026-11-30"
dependencies: []
files_to_modify:
  - "src/main/java/com/company/GymVerse/config/SecurityConfig.java"
files_to_create:
  - "src/main/java/com/company/GymVerse/member/controller/MemberController.java"
  - "src/main/java/com/company/GymVerse/member/factory/MemberOperation.java"
  - "src/main/java/com/company/GymVerse/member/factory/MemberFactory.java"
  - "src/main/java/com/company/GymVerse/member/request/enums/MemberRequestType.java"
  - "src/main/java/com/company/GymVerse/member/request/MemberRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/MemberResponse.java"
  - "src/main/java/com/company/GymVerse/member/helper/MemberContextHelper.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidations.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidationsImpl.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapper.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapperImpl.java"
  - "src/test/java/com/company/GymVerse/member/validations/MemberValidationsImplTest.java"
  - "src/test/java/com/company/GymVerse/member/MemberGatewayIntegrationTest.java"
---

# Story 6.2: Member Module Gateway Core (`/api/member`), Security & Member Context Infrastructure

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **Single Unified Endpoint**: `MemberController` MUST expose strictly ONE endpoint: `@PostMapping` on `@RequestMapping("/api/member")`.
> 5. **Factory Pattern**: Exactly one `MemberFactory` dispatching `MemberRequestType` to `MemberOperation` beans (`Map<MemberRequestType, MemberOperation>`), mirroring [`TenantAdminFactory`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/tenantAdmin/factory/TenantAdminFactory.java).

---

## 1. User Story

**As a** backend engineer building the Tenant Member API,  
**I want** the unified `/api/member` controller gateway, factory dispatcher, RBAC validations, 2-hop member context resolver, and request/response envelopes established,  
**So that** all Attendance, Friendship, and Membership operations plug in cleanly with consistent security and payload structure.

---

## 2. Technical Context & Alignment Details

### 2.1 `MemberRequestType` Enum (All 15 Operations)
Include all 15 legacy operations with `@JsonAlias` compatibility for the legacy typo:
- **Attendance (4):**
  - `CHECK_IN`
  - `CHECK_OUT`
  - `AUTO_CHECK_OUT`
  - `FETCH_ATTENDANCE_HISTORY`
- **Friendship (9):**
  - `SEARCH_MEMBER`
  - `SEND_FRIEND_REQUEST`
  - `ACCEPT_FRIEND_REQUEST`
  - `REJECT_FRIEND_REQUEST`
  - `REMOVED_FRIEND` *(with `@JsonAlias("REMOVE_FRIEND")`)*
  - `ADD_CUSTOM_NAME`
  - `GET_FRIEND_REQUESTS`
  - `GET_MY_FRIENDS`
  - `GET_FRIEND_DETAIL`
- **Membership (2):**
  - `FETCH_CURRENT_MEMBERSHIP` *(with `@JsonAlias("FECTH_CURRENT_MEMBERSHIP")` so legacy typo payloads work transparently)*
  - `REQUEST_MEMBERSHIP`

### 2.2 `MemberRequest` & `MemberResponse` Envelopes
Mirror [`TenantAdminRequest.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/tenantAdmin/request/TenantAdminRequest.java) and [`TenantAdminResponse.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/tenantAdmin/response/TenantAdminResponse.java):
- **`MemberRequest`**:
  - `@JsonAlias({"requestType", "memberRequestType"}) private MemberRequestType memberRequestType;`
  - Nested payload fields (populated as Stories 6.3–6.6 add DTOs, or stubbed/declared cleanly):
    - `checkInRequest` / `checkOutRequest` / `autoCheckOutRequest` (`GeoCoordinatesRequest`: `latitude`, `longitude`)
    - `fetchAttendanceHistoryRequest` (`FetchAttendanceHistoryRequest`: `attendanceRange`)
    - `searchMemberRequest` (`SearchMemberRequest`: `query`)
    - `sendFriendRequest` / `acceptFriendRequest` / `rejectFriendRequest` / `removeFriendRequest` / `friendDetailRequest` (`FriendTargetRequest`: `receiverMemberId`, `senderMemberId`, `friendMemberId`)
    - `addCustomNameRequest` (`CustomFriendNameRequest`: `friendMemberId`, `customName`)
    - `requestMembershipRequest` (`RequestMembershipRequest`: `planId`, `note`)
  - **Backward-Compatibility Note:** Use `@JsonAlias` on nested sub-objects where helpful (e.g., `@JsonAlias({"geoCoordinates", "coordinates"})`) and keep nested field names 100% identical to legacy `MemberRequest` (`latitude`, `longitude`, `attendanceRange`, `query`, `receiverMemberId`, `senderMemberId`, `friendMemberId`, `customName`, `planId`, `note`).
- **`MemberResponse`**:
  - Standard v2 envelope fields: `message`, `status` (default `200`), `timestamp` (`Instant.now()`), `@JsonInclude(JsonInclude.Include.NON_NULL)`.
  - Typed nested response blocks for each operation group (created incrementally in Stories 6.3–6.6):
    - `checkInResponse`, `checkOutResponse`, `attendanceHistoryResponse` (`AttendanceHistoryData`)
    - `searchMembersResponse` (`List<MemberData>` / wrapper), `friendRequestsResponse`, `friendsDashboardResponse`, `friendDetailResponse` (`FriendDetailDto`)
    - `currentMembershipResponse`

### 2.3 Security & 2-Hop Member Context Resolution
- Update [`SecurityConfig.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/config/SecurityConfig.java) to explicitly include `.requestMatchers("/api/member/**").authenticated()`.
- **`MemberValidationsImpl.validateMemberContext()`**:
  1. Verify authenticated principal exists and is not `anonymousUser` (else `BadCredentialsException`).
  2. Verify `TenantContext.getCurrentTenant() != null` (else `ForbiddenException("Tenant-scoped member token required; master account tokens cannot access member endpoints")`).
  3. Verify `ROLE_MEMBER` authority is present on `Authentication.getAuthorities()` (else `ForbiddenException("Access denied: caller does not possess ROLE_MEMBER authority")`).
- **`MemberContextHelper.resolveCurrentMember()`** (mirrors [`TenantAdminContextHelper.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/tenantAdmin/helper/TenantAdminContextHelper.java)):
  1. Parse `centralUserId = Long.parseLong(authentication.getName())`.
  2. Look up `TenantUser` via `tenantUserRepository.findByCentralUserId(centralUserId)` (else `ResourceNotFoundException`).
  3. Look up `Member` via `memberRepository.findByUserId(tenantUser.getId())` (else `ResourceNotFoundException("Member profile not found for current user")`).

### 2.4 `MemberController` & `MemberFactory`
- `MemberController`: `@RestController`, `@RequestMapping("/api/member")`, `@CrossOrigin("*")`.
  - Validates `request != null && request.getMemberRequestType() != null` (else throws `BadRequestException("memberRequestType must not be null")`).
  - Dispatches to `memberFactory.getOperation(request.getMemberRequestType())`.
  - Returns `ResponseEntity.status(response.getStatus() > 0 ? response.getStatus() : 200).body(response)`.
- `MemberFactory`: Maps `List<MemberOperation>` into `EnumMap<MemberRequestType, MemberOperation>`; throws `BadRequestException("Unsupported memberRequestType: " + type)` when an operation is missing.

---

## 3. Acceptance Criteria

1. `/api/member` rejects unauthenticated calls (`401`), `MASTER_ACCOUNT` tokens (`403`), and `ROLE_TENANT_ADMIN` / non-`ROLE_MEMBER` tenant tokens (`403`).
2. `MemberContextHelper` resolves `centralUserId -> TenantUser -> Member` cleanly inside `TenantContext`.
3. Missing `memberRequestType` or unsupported `memberRequestType` returns standardized `400 BadRequest` `ErrorResponse` via `GlobalExceptionHandler`.
4. `MemberRequestType` accepts both `"FETCH_CURRENT_MEMBERSHIP"` and legacy `"FECTH_CURRENT_MEMBERSHIP"`.
5. Unit tests (`MemberValidationsImplTest`) and MockMvc gateway security tests (`MemberGatewayIntegrationTest`) pass.
