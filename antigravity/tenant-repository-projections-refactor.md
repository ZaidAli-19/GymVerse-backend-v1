# Task Log: Replace `Object[]` Aggregation Queries with Plain Domain-Organized Spring Data Projections

- **Date:** 2026-11-30
- **Branch:** `GymVerse/dev` (base commit `dc71223`, left uncommitted per `RULES.md` Rule 1)
- **Scope:** Refactor all 6 `GROUP BY` repository methods returning `List<Object[]>` to flat, non-generic Spring Data interface projections organized by domain, without altering any API contracts or DTOs.

## Changes Made

### 1. Domain-Organized Projection Interfaces (`src/main/java/com/company/GymVerse/repositories/tenant/projection/`)
- `finance/`
  - `ExpenseCategoryAmountProjection` (`getCategory()`, `getTotalAmount()`)
  - `PaymentModeAmountProjection` (`getPaymentMode()`, `getTotalAmount()`)
  - `RevenueTypeAmountProjection` (`getRevenueType()`, `getTotalAmount()`)
- `membership/`
  - `TierActiveMemberCountProjection` (`getTierName()`, `getThemeKey()`, `getActiveCount()`)
- `trainer/`
  - `TrainerAssignedCountProjection` (`getTrainerUserId()`, `getAssignedCount()`)

### 2. Tenant Repositories Updated (`AS` aliases + projection return types)
- `ExpenseRepository.sumAmountGroupedByCategoryBetween(...)` -> `List<ExpenseCategoryAmountProjection>` (`AS category`, `AS totalAmount`)
- `MemberMembershipRepository.countActiveMembersGroupedByTier(...)` -> `List<TierActiveMemberCountProjection>` (`AS tierName`, `AS themeKey`, `AS activeCount`)
- `MemberRepository.countAssignedMembersByTrainerUserIds(...)` -> `List<TrainerAssignedCountProjection>` (`AS trainerUserId`, `AS assignedCount`)
- `RevenueRepository.sumAmountGroupedByPaymentModeBetween(...)` -> `List<PaymentModeAmountProjection>` (`AS paymentMode`, `AS totalAmount`)
- `RevenueRepository.sumAmountGroupedByRevenueTypeBetween(...)` -> `List<RevenueTypeAmountProjection>` (`AS revenueType`, `AS totalAmount`)
- `RevenueRepository.sumAmountGroupedByRevenueType()` -> `List<RevenueTypeAmountProjection>` (`AS revenueType`, `AS totalAmount`)

### 3. Services & Unit Test Stubs Updated
- `FetchAdminDashboardService` — consumes `TierActiveMemberCountProjection` and `RevenueTypeAmountProjection`.
- `FetchFinanceOverviewService` — `aggregateByEnum(...)` accepts `Function<P, E>` and `Function<P, BigDecimal>` extractors cleanly without requiring a generic base projection interface.
- `FetchTrainersService` — consumes `TrainerAssignedCountProjection`.
- Updated repository proxy stubs in `DashboardAndLiveRosterServiceTest`, `FinanceServiceTest`, and `TrainersServiceTest`.

## Verification
- Ran `.\mvnw.cmd test "-Dtest=com.company.GymVerse.tenantAdmin.**" '-DargLine="-javaagent:C:\Users\ASUS\.m2\repository\net\bytebuddy\byte-buddy-agent\1.14.19\byte-buddy-agent-1.14.19.jar"'`
- Result: **50/50 tests passed** (`Tests run: 50, Failures: 0, Errors: 0, Skipped: 0`), covering both unit tests and MySQL integration tests (`DashboardIntegrationTest`, `FinanceSpecificationIntegrationTest`, `TrainersSpecificationIntegrationTest`).
- Confirmed zero `Object[]` occurrences remain in `src/` and all 8 protected classes in `com.company.GymVerse.multitanancy` remain untouched.
