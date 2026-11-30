# Task Log: Story 6.4 — Friendship Lifecycle: Member Search, Friend Requests & Custom Nicknames

- **Date:** 2026-11-30
- **Branch:** `GymVerse/dev` (base commit `dc71223`, local uncommitted changes per `RULES.md` Rule 1)
- **Story Spec:** [`story-6.4-friendship-search-requests-and-nicknames.md`](file:///D:/projects/GymVerse-Backend-v2/_bmad-output/planning-artifacts/phase-6-member/story-6.4-friendship-search-requests-and-nicknames.md)

## Summary of Implementation

1. **Repository Additions:**
   - [`MemberRepository.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/repositories/tenant/MemberRepository.java) — `findTop10ByUserFirstNameContainingIgnoreCaseOrUserLastNameContainingIgnoreCase`, `findByIdIn`.
   - [`CustomFriendRepository.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/repositories/tenant/CustomFriendRepository.java) — `existsByUserMemberIdAndFriendMemberId`, `findByUserMemberIdAndFriendMemberId`, `deleteByUserMemberIdAndFriendMemberId`.
   - [`FriendRequestRepository.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/repositories/tenant/FriendRequestRepository.java) — `findBySenderMemberIdAndStatus`.

2. **Friendship Lifecycle Services (`member/service/friendship/`):**
   - [`SearchMemberService.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/member/service/friendship/SearchMemberService.java) (`SEARCH_MEMBER`)
   - [`SendFriendRequestService.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/member/service/friendship/SendFriendRequestService.java) (`SEND_FRIEND_REQUEST`) — enforces self, already-friends, reverse-pending/accepted, and re-opens `REJECTED`/`REMOVED` rows safely under `uq_fr_sender_receiver`.
   - [`AcceptFriendRequestService.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/member/service/friendship/AcceptFriendRequestService.java) (`ACCEPT_FRIEND_REQUEST`) — creates bidirectional `CustomFriend` pairs.
   - [`RejectFriendRequestService.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/member/service/friendship/RejectFriendRequestService.java) (`REJECT_FRIEND_REQUEST`)
   - [`RemovedFriendService.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/member/service/friendship/RemovedFriendService.java) (`REMOVED_FRIEND`) — marks `ACCEPTED` row `REMOVED` and deletes both `CustomFriend` rows.
   - [`UpdateCustomFriendNameService.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/member/service/friendship/UpdateCustomFriendNameService.java) (`ADD_CUSTOM_NAME`)

3. **DTOs, Envelopes, Mapper & Validations:**
   - Added `SearchMemberRequest`, `FriendTargetRequest`, `CustomFriendNameRequest`, `MemberData`, `SearchMembersResponse`, and updated `MemberRequest`, `MemberResponse`, `MemberValidations`, and `MemberMapper`.

## Verification
- Ran `.\mvnw.cmd test "-Dtest=com.company.GymVerse.member.**" '-DargLine="-javaagent:C:\Users\ASUS\.m2\repository\net\bytebuddy\byte-buddy-agent\1.14.19\byte-buddy-agent-1.14.19.jar"'`
- **Result: 15/15 tests passed** (`Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`), including [`FriendshipLifecycleServiceTest.java`](file:///D:/projects/GymVerse-Backend-v2/src/test/java/com/company/GymVerse/member/service/friendship/FriendshipLifecycleServiceTest.java) and [`FriendshipLifecycleIntegrationTest.java`](file:///D:/projects/GymVerse-Backend-v2/src/test/java/com/company/GymVerse/member/service/friendship/FriendshipLifecycleIntegrationTest.java) end-to-end against MySQL.
- Confirmed zero modifications to all 8 protected classes in `com.company.GymVerse.multitanancy`.
