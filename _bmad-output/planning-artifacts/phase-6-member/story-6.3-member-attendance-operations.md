---
id: "story-6.3"
epic_id: "epic-phase-6-member"
title: "Member Attendance Gateway Operations (CHECK_IN, CHECK_OUT, AUTO_CHECK_OUT, FETCH_ATTENDANCE_HISTORY)"
status: "ready-for-review"
type: "feature"
created_at: "2026-11-30"
dependencies:
  - "story-6.1"
  - "story-6.2"
files_to_modify:
  - "src/main/java/com/company/GymVerse/member/request/MemberRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/MemberResponse.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapper.java"
  - "src/main/java/com/company/GymVerse/member/mapper/MemberMapperImpl.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidations.java"
  - "src/main/java/com/company/GymVerse/member/validations/MemberValidationsImpl.java"
files_to_create:
  - "src/main/java/com/company/GymVerse/member/helper/FriendStreakHook.java"
  - "src/main/java/com/company/GymVerse/member/helper/NoOpFriendStreakHook.java"
  - "src/main/java/com/company/GymVerse/member/request/attendance/GeoCoordinatesRequest.java"
  - "src/main/java/com/company/GymVerse/member/request/attendance/FetchAttendanceHistoryRequest.java"
  - "src/main/java/com/company/GymVerse/member/response/attendance/CheckInResponse.java"
  - "src/main/java/com/company/GymVerse/member/response/attendance/CheckOutResponse.java"
  - "src/main/java/com/company/GymVerse/member/service/attendance/MemberCheckInService.java"
  - "src/main/java/com/company/GymVerse/member/service/attendance/MemberCheckOutService.java"
  - "src/main/java/com/company/GymVerse/member/service/attendance/MemberAutoCheckOutService.java"
  - "src/main/java/com/company/GymVerse/member/service/attendance/MemberFetchAttendanceHistoryService.java"
  - "src/test/java/com/company/GymVerse/member/service/attendance/MemberAttendanceServiceTest.java"
  - "src/test/java/com/company/GymVerse/member/service/attendance/MemberAttendanceIntegrationTest.java"
---

# Story 6.3: Member Attendance Gateway Operations (`CHECK_IN`, `CHECK_OUT`, `AUTO_CHECK_OUT`, `FETCH_ATTENDANCE_HISTORY`)

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **Thin Delegation to `/attendance`**: All 4 services in `member/service/attendance/` MUST delegate geofence validation, DB session persistence, and history calculations to `AttendanceTrackingService` in `com.company.GymVerse.attendance` — **zero duplicated geofence or history math inside `member/`**.

---

## 1. User Story

**As a** gym member using the mobile app,  
**I want** to check in, manually check out, auto check out on geofence exit, and view my weekly/monthly/yearly attendance history through `/api/member`,  
**So that** my workout sessions are tracked accurately and synced with friend streaks and gym live occupancy.

---

## 2. Operations & Payload Contracts

### 2.1 `CHECK_IN` (`MemberCheckInService`)
- **Request (`checkInRequest` / `GeoCoordinatesRequest`):** `latitude` (Double, required), `longitude` (Double, required).
- **Flow:**
  1. `memberValidations.validateMemberContext()` & `validateCheckInRequest(request)`.
  2. `Member member = memberContextHelper.resolveCurrentMember();`
  3. `CheckInResult result = attendanceTrackingService.checkIn(member, lat, lng);`
  4. `friendStreakHook.onMemberCheckIn(member.getId(), result.getDate());`
  5. Return `MemberResponse` with `message = "Checked in successfully"`, `checkInResponse = CheckInResponse(checkInTime)`.

### 2.2 `CHECK_OUT` (`MemberCheckOutService`)
- **Request (`checkOutRequest` / `GeoCoordinatesRequest`):** `latitude` (Double, required), `longitude` (Double, required).
- **Flow:**
  1. `memberValidations.validateMemberContext()` & `validateCheckOutRequest(request)`.
  2. `Member member = memberContextHelper.resolveCurrentMember();`
  3. `CheckOutResult result = attendanceTrackingService.checkOut(member, lat, lng);`
  4. `friendStreakHook.onMemberCheckOut(member.getId(), result.getDate());` *(fixes legacy gap where `togetherCheckOuts` was defined on `FriendStreakService` but not called on checkout)*
  5. Return `MemberResponse` with `message = "Checked out successfully"`, `checkOutResponse = CheckOutResponse(checkOutTime, false)`.

### 2.3 `AUTO_CHECK_OUT` (`MemberAutoCheckOutService`)
- **Request (`autoCheckOutRequest` / `GeoCoordinatesRequest`):** `latitude` (Double, required), `longitude` (Double, required).
- **Flow:**
  1. `memberValidations.validateMemberContext()` & `validateAutoCheckOutRequest(request)`.
  2. `Member member = memberContextHelper.resolveCurrentMember();`
  3. `CheckOutResult result = attendanceTrackingService.autoCheckOut(member, lat, lng);`
  4. `friendStreakHook.onMemberCheckOut(member.getId(), result.getDate());`
  5. Return `MemberResponse` with `message = "Auto checked out successfully"`, `checkOutResponse = CheckOutResponse(checkOutTime, true)`.

### 2.4 `FETCH_ATTENDANCE_HISTORY` (`MemberFetchAttendanceHistoryService`)
- **Request (`fetchAttendanceHistoryRequest` / `FetchAttendanceHistoryRequest`):** `attendanceRange` (`AttendanceHistoryRange`: `WEEK | MONTH | YEAR`, required).
- **Flow:**
  1. `memberValidations.validateMemberContext()` & `validateFetchAttendanceHistory(request)`.
  2. `Member member = memberContextHelper.resolveCurrentMember();`
  3. `AttendanceHistoryData history = attendanceTrackingService.fetchAttendanceHistory(member.getId(), range);`
  4. Return `MemberResponse` with `message = "Attendance history fetched successfully"`, `attendanceHistoryResponse = history`.

### 2.5 Decoupled `FriendStreakHook` Strategy
- Define `FriendStreakHook` interface (`onMemberCheckIn(Long memberId, LocalDate date)`, `onMemberCheckOut(Long memberId, LocalDate date)`) and `@Service NoOpFriendStreakHook` in Story 6.3.
- In Story 6.5, `FriendStreakService` implements `FriendStreakHook` with `@Primary` (or replaces `NoOpFriendStreakHook`) so Story 6.3 compiles, runs, and passes tests independently before Story 6.5 is built.

---

## 3. Acceptance Criteria

1. All 4 operations route through `POST /api/member` (`MemberController` -> `MemberFactory`) with `ROLE_MEMBER`.
2. `CHECK_IN` fails inside `400` outside gym radius and `409` if already `PRESENT`; succeeds inside radius and creates an `AttendanceStatus.PRESENT` row.
3. `CHECK_OUT` fails inside `400` outside gym radius or when no active `PRESENT` session exists; succeeds inside radius setting `AttendanceStatus.CHECKED_OUT` and `autoCheckedOut = false`.
4. `AUTO_CHECK_OUT` fails inside `400` while still inside gym radius or when no active `PRESENT` session exists; succeeds outside radius setting `AttendanceStatus.AUTO_CHECKED_OUT` and `autoCheckedOut = true`.
5. `FETCH_ATTENDANCE_HISTORY` returns `WEEK` (`dailyBreakdown`), `MONTH` (`weeklyBreakdown`), and `YEAR` (`monthlyBreakdown`) metrics matching legacy math.
6. Unit tests (`MemberAttendanceServiceTest`) and MySQL integration tests (`MemberAttendanceIntegrationTest`) pass.
