---
id: "story-6.5"
epic_id: "epic-phase-6-member"
title: "Friends Dashboard, Friend Gym-Together Detail & Friend Streak Engine"
status: "ready-for-review"
type: "feature"
created_at: "2026-11-30"
dependencies:
  - "story-6.1"
  - "story-6.2"
  - "story-6.3"
  - "story-6.4"
files_to_modify:
  - "src/main/java/com/company/GymVerse/member/request/MemberRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/MemberResponse.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapper.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapperImpl.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidations.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidationsImpl.java"
files_to_create:
  - "src/main/java/com/company/GymVerse/member/helper/FriendStreakStats.java"
  - "src/main/java/com/company/GymVerse/member/helper/FriendStreakService.java"
  - "src/main/java/com/company/GymVerse/member/response/friendship/FriendDto.java"
  - "src/main/java/com/company/GymVerse/member/response/friendship/FriendDetailDto.java"
  - "src/main/java/com/company/GymVerse/member/response/friendship/FriendRequestsResponse.java"
  - "src/main/java/com/company/GymVerse/member/response/friendship/FriendsDashboardResponse.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/FetchFriendRequestsService.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/FriendsDashboardService.java"
  - "src/main/java/com/company/GymVerse/member/service/friendship/FriendGymTogetherDetailService.java"
  - "src/test/java/com/company/GymVerse/member/helper/FriendStreakServiceTest.java"
  - "src/test/java/com/company/GymVerse/member/service/friendship/FriendsDashboardAndDetailServiceTest.java"
  - "src/test/java/com/company/GymVerse/member/service/friendship/FriendsDashboardIntegrationTest.java"
---

# Story 6.5: Friends Dashboard, Friend Gym-Together Detail & Friend Streak Engine

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **Reuse `/attendance` for Live Status**: Query `inGymNow` via `AttendanceQueryPort` (e.g., `getLiveMemberIds()` / `getMemberAttendanceSnapshot(friendMemberId)`) rather than duplicating live session queries inside `member/`.

---

## 1. User Story

**As a** gym member,  
**I want** to view my pending sent/received friend requests, my friends dashboard with live in-gym status and shared workout streaks, and detailed gym-together stats for a specific friend,  
**So that** I can track workout streaks and see when my gym buddies are training live.

---

## 2. Legacy Reference & v2 Alignment

Inspect legacy implementations at:
- `D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality\factoryServices\FriendShip\helperClass\{FriendStreakService,FriendStreakStats}.java`
- `D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality\factoryServices\FriendShip\{FetchFriendRequestsService,FriendDashBoardService,FriendGymTogetherDetailService}.java`

### Required v2 Alignments
1. **`FriendStreakService` implementing `FriendStreakHook` (`@Primary`)**:
   - Canonical pair ordering: `member1Id = Math.min(a, b)`, `member2Id = Math.max(a, b)` matching `uq_fs_members`.
   - When creating a new `FriendStreak` row, resolve `Member` references (`memberRepository.getReferenceById(member1Id)`, `memberRepository.getReferenceById(member2Id)`) since v2 `FriendStreak` maps `@ManyToOne Member member1` / `member2`.
   - `onMemberCheckIn(memberId, date)`: for each `CustomFriend`, if `attendanceRepository.existsByMemberIdAndDate(friendId, date)` is true, update `currentStreak` (increment if `lastStreakDate == date.minusDays(1)`, else reset to `1`), `longestStreak`, `togetherCheckIns + 1`, `lastStreakDate = date`. Guard against double-counting on the same date (`lastStreakDate.isEqual(date)`).
   - `onMemberCheckOut(memberId, date)`: for each `CustomFriend`, if `attendanceRepository.existsByMemberIdAndDateAndCheckOutTimeIsNotNull(friendId, date)` is true, increment `togetherCheckOuts` and set `lastCheckoutTogetherDate = date` (guarded if already counted today).
2. **`inGymNow` via `/attendance` (`AttendanceQueryPort`)**:
   - `FriendsDashboardService` calls `attendanceQueryPort.getLiveMemberIds()` **once** into a `Set<Long>` (avoiding N+1 per-friend queries!) and sets `inGymNow = liveMemberIds.contains(friendMember.getId())`.
   - `FriendGymTogetherDetailService` checks `attendanceQueryPort.getMemberAttendanceSnapshot(friendMemberId).isCheckedInToday()` (or `getLiveMemberIds().contains(friendMemberId)`).
3. **`friendsSince` Date Conversion (`Instant` -> `LocalDate`)**:
   - Convert `friendship.getCreatedAt()` (`Instant`) using the gym's timezone (`ZoneId`, or `ZoneOffset.UTC`) via `.atZone(zoneId).toLocalDate()`.
4. **`FriendDetailDto.avgPerWeek` Math**:
   - Preserve exact legacy formula: `long weeks = ChronoUnit.WEEKS.between(friendsSince, LocalDate.now(zoneId)); long safeWeeks = Math.max(weeks, 1); avgPerWeek = Math.round((stats.togetherCheckIns() / (double) safeWeeks) * 10.0) / 10.0;`

---

## 3. Operations Breakdown (3 Operations)

1. **`GET_FRIEND_REQUESTS` (`FetchFriendRequestsService`)**:
   - Fetches `PENDING` received and sent `FriendRequest` records for the current member.
   - Maps sender/receiver `Member`s to `FriendDto` (`name`, `memberId`, `userId`, `gymId`, `currentStreak = 0`).
   - Returns `FriendRequestsResponse` (`receivedRequestsList`, `sentRequestsList`) + `message = "Friend requests fetched successfully"`.
2. **`GET_MY_FRIENDS` (`FriendsDashboardService`)**:
   - Fetches `CustomFriend` records for current member, resolves friend `Member`s, batch-fetches live member IDs from `AttendanceQueryPort`, computes display name (`customName` if non-blank else `firstName + " " + lastName`), fetches `FriendStreakStats`, and counts `PENDING` received/sent requests.
   - Returns `FriendsDashboardResponse` (`totalFriends`, `receivedRequests`, `sentRequests`, `friends`) + `message = "Friends fetched successfully"`.
3. **`GET_FRIEND_DETAIL` (`FriendGymTogetherDetailService`)**:
   - Input: `friendMemberId` (required).
   - Verifies active `CustomFriend` relationship (else `BadRequestException("This member is not in your friends list")`).
   - Builds `FriendDetailDto` (`name`, `customName`, `memberId`, `userId`, `gymId`, `inGymNow`, `togetherCheckIns`, `togetherCheckOuts`, `currentStreak`, `bestStreak`, `avgPerWeek`, `friendsSince`, `lastTogether`).
   - Returns `message = "Friend detail fetched successfully"`.

---

## 4. Acceptance Criteria

1. Check-in by two friends on the same day increments `togetherCheckIns` and consecutive-day `currentStreak` / `longestStreak` without double-counting within the same day.
2. Check-out by two friends on the same day increments `togetherCheckOuts` without double-counting within the same day.
3. `GET_MY_FRIENDS` uses `customName` fallback, batched `AttendanceQueryPort.getLiveMemberIds()` for `inGymNow`, and accurate pending request counts.
4. `GET_FRIEND_DETAIL` rejects non-friends and returns accurate `avgPerWeek`, `friendsSince`, and streak metrics.
5. Unit tests (`FriendStreakServiceTest`, `FriendsDashboardAndDetailServiceTest`) and MySQL integration tests (`FriendsDashboardIntegrationTest`) pass.
