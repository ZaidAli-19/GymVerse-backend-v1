---
id: "story-6.1"
epic_id: "epic-phase-6-member"
title: "Reusable Attendance Engine (com.company.GymVerse.attendance), Geofencing & Live Query Port"
status: "ready-for-review"
type: "foundation"
created_at: "2026-11-30"
dependencies: []
files_to_modify:
  - "src/main/java/com/company/GymVerse/repositories/tenant/AttendanceRepository.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryStubImpl.java"
  - "src/test/java/com/company/GymVerse/attendance/service/AttendanceQueryStubAndThemeTest.java"
files_to_create:
  - "src/main/java/com/company/GymVerse/attendance/enums/AttendanceHistoryRange.java"
  - "src/main/java/com/company/GymVerse/attendance/util/GeoUtil.java"
  - "src/main/java/com/company/GymVerse/attendance/util/AttendanceHistoryCalculator.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/CheckInResult.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/CheckOutResult.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/AttendanceHistoryData.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/DailyAttendanceData.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/WeeklyAttendanceData.java"
  - "src/main/java/com/company/GymVerse/attendance/dto/MonthlyAttendanceData.java"
  - "src/main/java/com/company/GymVerse/attendance/validations/AttendanceGeofenceValidations.java"
  - "src/main/java/com/company/GymVerse/attendance/validations/AttendanceGeofenceValidationsImpl.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceTrackingService.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceTrackingServiceImpl.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryServiceImpl.java"
  - "src/test/java/com/company/GymVerse/attendance/service/AttendanceTrackingServiceTest.java"
  - "src/test/java/com/company/GymVerse/attendance/service/AttendanceQueryServiceIntegrationTest.java"
---

# Story 6.1: Reusable Attendance Engine (`com.company.GymVerse.attendance`), Geofencing & Live Query Port

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **Zero Member/Friendship Coupling in `/attendance`**: The `com.company.GymVerse.attendance` package MUST NOT import anything from `com.company.GymVerse.member` (no `FriendStreakService`, no `CustomFriend`, no `MemberRequest`), so Admin, Trainer, Staff, and Member modules can all reuse `/attendance` cleanly.
> 5. **Preserve Phase 5 `AttendanceQueryPort` Signatures**: Keep [`AttendanceQueryPort.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryPort.java) binary-compatible so all 6 existing `tenantAdmin` callers continue to compile untouched.

---

## 1. User Story

**As a** platform architect,  
**I want** geofence check-in/check-out, attendance history analytics, and live gym occupancy queries implemented cleanly inside the reusable `com.company.GymVerse.attendance` package,  
**So that** the Member module (Phase 6), Tenant Admin module (Phase 5 live hooks), and future Trainer/Staff modules share one decoupled attendance engine.

---

## 2. Legacy Reference & v2 Alignment Rules

Inspect legacy implementations at:
- `D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality\Util\GeoUtil.java`
- `D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality\validations\attendenceValidation\AttendanceValidationsImpl.java`
- `D:\projects\GymVerse-Backend\4Unknown\src\main\java\com\company\GymVerse\membersFunctionality\factoryServices\Attendance\{CheckInService,CheckOutService,AutoCheckOutService,FetchAttendanceHistoryService}.java`

### Required v2 Alignments
1. **Timestamps (`Instant` vs `LocalDateTime`) & Timezone**:
   - v2 [`Attendance.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/models/tenant/Attendance.java) stores `Instant checkInTime` and `Instant checkOutTime` (`DATETIME(6)`), and `LocalDate date`.
   - Resolve the gym's `ZoneId` from `GymConfig.getTimeZone()` (falling back safely to `ZoneOffset.UTC` if blank/invalid) when deriving `LocalDate today = LocalDate.now(zoneId)` and formatting `DailyAttendanceData` (`checkInTime` / `checkOutTime` strings).
   - Keep `checkInTime` / `checkOutTime` on `CheckInResult` / `CheckOutResult` as `Instant` (matching v2 `TenantAdmin` response DTOs).
2. **`AttendanceStatus` Enum Alignment**:
   - Legacy used `DailyCheckInStatus.CHECKED_IN` and `CHECKED_OUT`.
   - v2 [`AttendanceStatus.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/models/tenant/enums/AttendanceStatus.java) defines:
     - `PRESENT` -> active checked-in session (`checkOutTime == null`)
     - `CHECKED_OUT` -> manual check-out (`autoCheckedOut = false`)
     - `AUTO_CHECKED_OUT` -> geofence exit auto check-out (`autoCheckedOut = true`)
   - Update queries accordingly (`status = AttendanceStatus.PRESENT` represents currently in-gym / active session).
3. **Exception Types**:
   - Replace raw `IllegalArgumentException` with `BadRequestException` / `ConflictException` / `ResourceNotFoundException` from `com.company.GymVerse.exceptions.common`:
     - Null coordinates / missing `attendanceRange` / outside gym radius on `CHECK_IN` or `CHECK_OUT` / still inside gym radius on `AUTO_CHECK_OUT` -> `BadRequestException`.
     - Missing `GymConfig` -> `ResourceNotFoundException` (or `BadRequestException` if preferred — document clearly).
     - Already checked in (`PRESENT` session exists) -> `ConflictException("User already checked in. Please checkout first.")`.
     - No active `PRESENT` session on `CHECK_OUT` / `AUTO_CHECK_OUT` -> `BadRequestException("No active session found")`.

---

## 3. Technical Scope & Implementation Details

### 3.1 Repository Additions (`AttendanceRepository.java`)
Add needed Spring Data query methods (preserving existing `findByMemberIdAndDate` and `findByDate`):
- `Optional<Attendance> findTopByMemberIdAndStatusOrderByCheckInTimeDesc(Long memberId, AttendanceStatus status);`
- `List<Attendance> findByMemberIdAndDateBetweenOrderByDateAsc(Long memberId, LocalDate startDate, LocalDate endDate);`
- `List<Attendance> findByMemberIdOrderByDateDescCheckInTimeDesc(Long memberId);` *(for lifetime visit count & streak in `getMemberAttendanceSnapshot`)*
- `List<Attendance> findByStatusOrderByCheckInTimeDesc(AttendanceStatus status);` *(for live `PRESENT` sessions across the gym)*
- `boolean existsByMemberIdAndDate(Long memberId, LocalDate date);` *(used by FriendStreakService in Story 6.5)*
- `boolean existsByMemberIdAndDateAndCheckOutTimeIsNotNull(Long memberId, LocalDate date);` *(used by FriendStreakService in Story 6.5)*
- `long countByMemberId(Long memberId);`
- `long countByMemberIdAndStatus(Long memberId, AttendanceStatus status);`

### 3.2 Reusable Tracking & Geofence Components (`attendance/`)
1. **`GeoUtil`**: Haversine distance calculation (`earthRadiusMeters = 6371000`), `isInsideGym(userLat, userLng, gymLat, gymLng, radiusInMeters)`.
2. **`AttendanceGeofenceValidations` & `Impl`**:
   - `GymConfig validateInsideGym(Double latitude, Double longitude, String outsideMessage)`
   - `GymConfig validateOutsideGym(Double latitude, Double longitude, String insideMessage)`
   - `void validateNoActiveSession(Long memberId)` (checks `status == AttendanceStatus.PRESENT`)
   - `Attendance validateActiveSession(Long memberId)` (returns `Attendance` with `status == AttendanceStatus.PRESENT`)
   - `ZoneId resolveGymZoneId()` (reads `GymConfigRepository.findTopByOrderByIdAsc()`, defaults to `ZoneOffset.UTC`)
3. **`AttendanceTrackingService` & `Impl`** (`@Transactional(transactionManager = "tenantTransactionManager")`):
   - `CheckInResult checkIn(Member member, Double latitude, Double longitude)` -> validates inside radius & no active session, saves `Attendance` (`date = LocalDate.now(zone)`, `checkInTime = Instant.now()`, `status = AttendanceStatus.PRESENT`, `autoCheckedOut = false`), returns `CheckInResult(memberId, date, checkInTime)`.
   - `CheckOutResult checkOut(Member member, Double latitude, Double longitude)` -> validates inside radius & active `PRESENT` session, sets `checkOutTime = Instant.now()`, `status = AttendanceStatus.CHECKED_OUT`, `autoCheckedOut = false`, saves and returns `CheckOutResult(memberId, date, checkOutTime, false)`.
   - `CheckOutResult autoCheckOut(Member member, Double latitude, Double longitude)` -> validates **outside** radius & active `PRESENT` session, sets `checkOutTime = Instant.now()`, `status = AttendanceStatus.AUTO_CHECKED_OUT`, `autoCheckedOut = true`, saves and returns `CheckOutResult(memberId, date, checkOutTime, true)`.
   - `AttendanceHistoryData fetchAttendanceHistory(Long memberId, AttendanceHistoryRange range)` -> delegates calculation to `AttendanceHistoryCalculator` with exact legacy WEEK / MONTH / YEAR semantics:
     - `WEEK` (Monday–Sunday) -> populates `dailyBreakdown` (`day`, `date`, `status` = `PRESENT` / `ABSENT` / `REST`, `checkInTime`, `checkOutTime`, `duration`)
     - `MONTH` (1st–end of month, split into 7-day buckets `"Week 1"`, `"Week 2"`, ...) -> populates `weeklyBreakdown`
     - `YEAR` (Jan–Dec) -> populates `monthlyBreakdown`
     - Summary fields: `range`, `percentage`, `present`, `absent`, `restDays`, `averageSession` (`"0m"` if `present == 0`), `totalHours`, `currentStreak`, `bestStreak`.
     *(Note: preserve legacy formatting `"Xm"`, `"Xh"`, `"Xh Ym"`.)*

### 3.3 Replacing `AttendanceQueryStubImpl` with `AttendanceQueryServiceImpl`
- Annotate `AttendanceQueryServiceImpl` with `@Service` + `@Primary` (or remove `@Service` from `AttendanceQueryStubImpl`—keeping `AttendanceQueryStubImpl` only if unit tests instantiate it directly, e.g., `DashboardAndLiveRosterServiceTest`, `MembersServiceTest`, `TrainersServiceTest`). **Important:** Check `AttendanceQueryStubAndThemeTest.java` and existing Phase 5 unit tests that call `new AttendanceQueryStubImpl()` directly before altering `AttendanceQueryStubImpl`! Keeping `AttendanceQueryStubImpl` as a plain helper/stub class (removing `@Service`, or marking `AttendanceQueryServiceImpl` as `@Primary`) ensures zero regressions in existing unit tests!
- Implement all 5 `AttendanceQueryPort` methods in `AttendanceQueryServiceImpl` (`@Transactional(readOnly = true, transactionManager = "tenantTransactionManager")`):
  1. `getLiveAttendanceSummary(LocalDate expiringSoonCutoff)`:
     - Fetch all active open sessions (`status == AttendanceStatus.PRESENT`).
     - Resolve primary memberships & `MembershipCalculationHelper.resolveMemberStatus(...)` for each live member.
     - Compute `liveMembersCount`, `liveTrialCount`, `liveExpiredCount`, `liveExpiringSoonCount` (active non-expired non-trial membership with `!endDate.isAfter(expiringSoonCutoff)`), and `avgTimeSpentMinutes` (`Duration.between(checkInTime, Instant.now()).toMinutes()`).
  2. `getMemberAttendanceSnapshot(Long memberId)`:
     - Compute `totalVisitCount` (`countByMemberId(memberId)` or distinct dates), `currentStreak` (consecutive days ending today or yesterday), `checkedInToday` (active `PRESENT` session for today/open), `checkInTime`, and `elapsedMinutes`.
  3. `getTrainerAttendanceSummary()`:
     - Keep `activeLiveTrainersCount = 0L`, `avgAttendanceRate = 0.0` with `// TODO [TRAINER-MODULE]: Populate once trainer_attendance tracking is implemented` (since `attendance` table in V1 is member-scoped).
  4. `getLiveMemberIds()`:
     - Return distinct `member.id` values with `status == AttendanceStatus.PRESENT`.
  5. `getLiveRoster(String search, String membershipFilter, Pageable pageable)`:
     - Query active `PRESENT` sessions, filter by `search` (firstName, lastName, fullName, gymId, email, phoneNumber) and `membershipFilter` (`ALL`, `EXPIRED`, `TRIAL`), sort (`checkInTime`, `memberName`, `elapsedMinutes`), and paginate into `Page<LiveRosterEntry>`.

---

## 4. Acceptance Criteria

1. `GeoUtil` accurately evaluates Haversine distance inside/outside `GymConfig` radius.
2. `AttendanceTrackingService` handles `checkIn`, `checkOut`, `autoCheckOut`, and `fetchAttendanceHistory` (`WEEK`, `MONTH`, `YEAR`) using `Instant` + `GymConfig.timeZone` + `AttendanceStatus` (`PRESENT`, `CHECKED_OUT`, `AUTO_CHECKED_OUT`).
3. `AttendanceQueryServiceImpl` replaces `AttendanceQueryStubImpl` as the active `AttendanceQueryPort` bean, lighting up Phase 5 Admin Dashboard, Members Summary/Directory/Details, and Live Roster against real MySQL `attendance` rows.
4. Existing Phase 5 unit tests (`new AttendanceQueryStubImpl()`) and all Phase 5 MySQL integration tests continue to pass 100%.
5. Dedicated unit tests (`AttendanceTrackingServiceTest`) and MySQL integration tests (`AttendanceQueryServiceIntegrationTest`) pass.
