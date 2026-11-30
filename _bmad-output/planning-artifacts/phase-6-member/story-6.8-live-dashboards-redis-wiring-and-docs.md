---
id: "story-6.8"
epic_id: "epic-phase-6-member"
title: "Redis-Backed Live Dashboard & Roster Queries, Batch Lookup & API Docs"
status: "ready-for-development"
type: "enhancement"
created_at: "2026-11-30"
dependencies:
  - "story-6.1"
  - "story-6.7"
files_to_modify:
  - "src/main/java/com/company/GymVerse/repositories/tenant/AttendanceRepository.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryPort.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryServiceImpl.java"
  - "src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryStubImpl.java"
  - "src/main/java/com/company/GymVerse/tenantAdmin/service/members/FetchMembersService.java"
  - "src/main/java/com/company/GymVerse/tenantAdmin/service/members/FetchMembersSummaryService.java"
  - "src/main/java/com/company/GymVerse/tenantAdmin/service/dashboard/FetchAdminDashboardService.java"
  - "src/main/java/com/company/GymVerse/tenantAdmin/specifications/members/MemberSpecification.java"
  - "docs/payloads.md"
  - "antigravity/project-context.md"
files_to_create:
  - "src/test/java/com/company/GymVerse/attendance/service/AttendanceQueryRedisHybridTest.java"
  - "antigravity/story-6.7-live-attendance-kafka-redis-websocket.md"
  - "antigravity/story-6.8-live-dashboards-redis-wiring-and-docs.md"
---

# Story 6.8: Redis-Backed Live Dashboard & Roster Queries, Batch Lookup & API Docs

## ⚠️ MANDATORY DIRECTIVES FOR IMPLEMENTING AGENTS
> 1. Strictly adhere to [`RULES.md`](file:///D:/projects/GymVerse-Backend-v2/RULES.md) and [`PROMPT.md`](file:///D:/projects/GymVerse-Backend-v2/PROMPT.md).
> 2. **NEVER** run `git commit` or `git push` autonomously.
> 3. **Protected Multitenancy Invariant**: All classes in `com.company.GymVerse.multitanancy` remain **100% byte-for-byte untouched**.
> 4. **Zero Breaking Signature Changes**: Keep all existing [`AttendanceQueryPort.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryPort.java) method signatures 100% intact for Phase 5 & Phase 6 callers.

---

## 1. User Story

**As a** tenant admin and gym member,  
**I want** Admin Dashboard, Live Roster, Members Directory, and Friends live occupancy views to read live presence from the Redis live store (with automatic MySQL fallback) and use batched queries instead of per-member lookups,  
**So that** all previously deferred live-attendance hooks work fast, accurately, and cleanly end-to-end.

---

## 2. Scope & Deliverables

### 2.1 Wire `AttendanceQueryServiceImpl` to Redis Live Store + MySQL Fallback
- Update [`AttendanceQueryServiceImpl.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/attendance/service/AttendanceQueryServiceImpl.java):
  - `getLiveMemberIds()`, `getLiveAttendanceSummary(...)`, and `getLiveRoster(...)` check [`LiveAttendanceCacheService`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/attendance/service/LiveAttendanceCacheService.java) for the current tenant (`TenantContext.getCurrentTenant()`).
  - If Redis has live entries for the tenant, serve live IDs / roster / live counts from the Redis Hash (recomputing live `elapsedMinutes` against `Instant.now()`).
  - If the Redis Hash does not exist yet or Redis is unavailable, transparently fall back to tenant MySQL (`AttendanceRepository`) and warm the Redis Hash so cold starts and test environments always stay accurate.
- Automatically lights up:
  - `FetchAdminDashboardService` (`liveMembers`, `liveExpiringSoonCount`)
  - `FetchLiveRosterService`
  - `FetchMembersSummaryService` (`liveMembersCount`)
  - `FetchMembersService` (`statusFilter = LIVE`)
  - `FriendsDashboardService` & `FriendGymTogetherDetailService` (`inGymNow`)

### 2.2 Eliminate `N+1` `checkedInToday` Query & Clean Up Resolved TODOs
- Add batched query in [`AttendanceRepository.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/repositories/tenant/AttendanceRepository.java): `Set<Long> findMemberIdsWithAttendanceOnDate(Collection<Long> memberIds, LocalDate date)` (or `getCheckedInTodayMemberIds(Collection<Long>)` on `AttendanceQueryPort` with a default method so unit mocks stay compatible).
- Update [`FetchMembersService.java`](file:///D:/projects/GymVerse-Backend-v2/src/main/java/com/company/GymVerse/tenantAdmin/service/members/FetchMembersService.java#L80-L87) to fetch `checkedInToday` for the current page in **1 batched query** instead of calling `getMemberAttendanceSnapshot(member.getId())` per row.
- Clean up stale `// TODO [ATTENDANCE-MODULE]` comments in:
  - `FetchAdminDashboardService.java`
  - `FetchMembersSummaryService.java`
  - `FetchMembersService.java`
  - `MemberSpecification.java`
  - `AttendanceQueryStubImpl.java` *(update javadoc cleanly while keeping `// TODO [TRAINER-MODULE]` in `AttendanceQueryServiceImpl.getTrainerAttendanceSummary()` for Phase 7)*.

### 2.3 Documentation & Full Regression Verification
- Add **WebSocket Live Attendance** specification (`/ws` handshake, `TENANT_ACCOUNT` auth, `/topic/live-attendance/{tenantDbName}` topic, and `LiveAttendanceBroadcast` JSON payload) to [`docs/payloads.md`](file:///D:/projects/GymVerse-Backend-v2/docs/payloads.md).
- Update [`antigravity/project-context.md`](file:///D:/projects/GymVerse-Backend-v2/antigravity/project-context.md) with Stories `6.7` & `6.8` completed and full test pass count.
- Run the complete Maven test suite (`.\mvnw.cmd test ...`) with 0 failures/errors/skipped.
