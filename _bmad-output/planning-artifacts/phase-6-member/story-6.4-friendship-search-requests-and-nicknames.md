---
id: "story-6.4"
epic_id: "epic-phase-6-member"
title: "Friendship Lifecycle: Member Search, Friend Requests & Custom Nicknames"
status: "ready-for-review"
type: "feature"
created_at: "2026-11-30"
dependencies:
  - "story-6.2"
files_to_modify:
  - "src/main/java/com/company/GymVerse/repositories/tenant/MemberRepository.java"
  - "src/main/java/com/company/GymVerse/repositories/tenant/CustomFriendRepository.java"
  - "src/main/java/com/company/GymVerse/repositories/tenant/FriendRequestRepository.java"
  - "src/main/java/com/company/GymVerse/member/request/MemberRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/MemberResponse.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapper.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapperImpl.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidations.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidationsImpl.java"
files_to_create:
  - "src/main/java/com/company/GymVerse/member/request/friendship/SearchMemberRequest.java"
  - "src/main/java/com/company/GymVerse/member/request/friendship/FriendTargetRequest.java"
  - "src/main/java/com/company/GymVerse/member/request/friendship/CustomFriendNameRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/friendship/MemberData.java"
  - "src/main/java/com/company/GymVerse/member/response/friendship/SearchMembersResponse.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/SearchMemberService.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/SendFriendRequestService.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/AcceptFriendRequestService.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/RejectFriendRequestService.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/RemovedFriendService.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/UpdateCustomFriendNameService.java"
  - "src/test/java/com/company/GymVerse/member/service/friendship/FriendshipLifecycleServiceTest.java"
  - "src/test/java/com/company/GymVerse/member/service/friendship/FriendshipLifecycleIntegrationTest.java"
---

# Story 6.4: Friendship Lifecycle: Member Search, Friend Requests & Custom Nicknames

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **Member-Exclusive Scope**: All Friendship services, DTOs, and helpers live inside `com.company.GymVerse.member` (NOT in `/attendance`).

---

## 1. User Story

**As a** gym member,  
**I want** to search other members by gym ID or name, send/accept/reject friend requests, remove friends, and assign custom nicknames to my friends,  
**So that** I can manage my workout buddies cleanly within my gym tenant.

---

## 2. Legacy Reference & v2 Entity Alignment

Inspect legacy implementations at:
- `D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality\factoryServices\FriendShip\{SearchMemberService,SendFriendRequestService,AcceptFriendRequestService,RejectFriendRequestService,RemovedFriendService,UpdateCustomFriendNameService}.java`

### Required v2 Alignments
1. **JPA Entity Associations**:
   - v2 [`FriendRequest.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/models/tenant/FriendRequest.java) uses `Member senderMember` and `Member receiverMember`.
   - v2 [`CustomFriend.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/models/tenant/CustomFriend.java) uses `Member userMember`, `Member friendMember`, and `Instant createdAt` (`@PrePersist`).
2. **Unique Constraint Safety (`uq_fr_sender_receiver`)**:
   - In `V1__init_tenant_schema.sql`, `friend_requests` enforces `UNIQUE (sender_member_id, receiver_member_id)`.
   - On `SEND_FRIEND_REQUEST`:
     - Block self-request (`BadRequestException`).
     - Block if already friends (`ConflictException`).
     - Check forward `(sender, receiver)` and reverse `(receiver, sender)`:
       - If an active `PENDING` or `ACCEPTED` request exists in either direction -> throw `ConflictException("Friend request already exists")`.
       - If an old `REJECTED` or `REMOVED` row exists for `(sender, receiver)` -> update its `status` back to `FriendRequestStatus.PENDING` and save (avoiding `ConstraintViolationException` on `uq_fr_sender_receiver`).
       - Otherwise insert a new `FriendRequest` (`PENDING`).
3. **Repository Additions**:
   - `MemberRepository`:
     - `List<Member> findTop10ByUserFirstNameContainingIgnoreCaseOrUserLastNameContainingIgnoreCase(String firstName, String lastName);`
     - `List<Member> findByIdIn(Collection<Long> ids);`
   - `CustomFriendRepository`:
     - `boolean existsByUserMemberIdAndFriendMemberId(Long userMemberId, Long friendMemberId);`
     - `Optional<CustomFriend> findByUserMemberIdAndFriendMemberId(Long userMemberId, Long friendMemberId);`
     - `void deleteByUserMemberIdAndFriendMemberId(Long userMemberId, Long friendMemberId);`
   - `FriendRequestRepository`:
     - `List<FriendRequest> findBySenderMemberIdAndStatus(Long senderId, FriendRequestStatus status);`
     *(already has `findBySenderMemberIdAndReceiverMemberId`, `findByReceiverMemberIdAndStatus`, `findBySenderMemberIdAndReceiverMemberIdAndStatus`)*

---

## 3. Operations Breakdown (6 Operations)

1. **`SEARCH_MEMBER` (`SearchMemberService`)**:
   - Validates `ROLE_MEMBER` context and non-blank `query`.
   - Checks exact `memberRepository.findByGymId(query.trim())` first; if absent, queries `findTop10ByUserFirstNameContainingIgnoreCaseOrUserLastNameContainingIgnoreCase(q, q)`.
   - Maps to `MemberData` (`name`, `memberId`, `gymId`, `userId`, `email` — exact legacy field names) inside `SearchMembersResponse` (`members`).
2. **`SEND_FRIEND_REQUEST` (`SendFriendRequestService`)**:
   - Input: `receiverMemberId`.
   - Validates receiver exists (`ResourceNotFoundException`), not self, not already friends, no pending/accepted conflict; creates or re-opens `FriendRequest(PENDING)`.
   - Returns `message = "Friend request sent"`.
3. **`ACCEPT_FRIEND_REQUEST` (`AcceptFriendRequestService`)**:
   - Input: `senderMemberId`.
   - Validates `FriendRequest(sender, currentMember)` exists and is `PENDING`.
   - Sets status `ACCEPTED` and saves **two bidirectional `CustomFriend` rows** (`sender -> receiver` and `receiver -> sender`) inside `@Transactional("tenantTransactionManager")`.
   - Returns `message = "Friend request accepted"`.
4. **`REJECT_FRIEND_REQUEST` (`RejectFriendRequestService`)**:
   - Input: `senderMemberId`.
   - Validates `FriendRequest(sender, currentMember)` exists and is `PENDING`; sets status `REJECTED`.
   - Returns `message = "Friend request rejected"`.
5. **`REMOVED_FRIEND` (`RemovedFriendService`)**:
   - Input: `friendMemberId`.
   - Finds `FriendRequest` in either direction `(me, friend)` or `(friend, me)`, verifies `status == ACCEPTED`, sets `status = REMOVED`, and deletes both `CustomFriend` rows inside `@Transactional("tenantTransactionManager")`.
   - Returns `message = "Friend removed successfully"`.
6. **`ADD_CUSTOM_NAME` (`UpdateCustomFriendNameService`)**:
   - Input: `friendMemberId`, `customName` (non-blank, max 100 chars per DB column `VARCHAR(100)`).
   - Finds `CustomFriend(currentMember, friendMember)` (only updates caller's nickname for the friend), trims and saves.
   - Returns `message = "Custom name updated successfully"`.

---

## 4. Acceptance Criteria

1. `SEARCH_MEMBER` prioritizes exact `gymId` match, falling back to top-10 case-insensitive first/last name matches.
2. `SEND_FRIEND_REQUEST` enforces self, already-friends, reverse-pending, and `uq_fr_sender_receiver` safety cleanly.
3. `ACCEPT_FRIEND_REQUEST` creates bidirectional `CustomFriend` entries transactionally; `REMOVED_FRIEND` marks `REMOVED` and deletes both `CustomFriend` entries transactionally.
4. `REJECT_FRIEND_REQUEST` and `ADD_CUSTOM_NAME` enforce ownership and state invariants (`PENDING` for reject, active friend for nickname).
5. Unit tests (`FriendshipLifecycleServiceTest`) and MySQL integration tests (`FriendshipLifecycleIntegrationTest`) pass.
