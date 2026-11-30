# API Contract & Payloads Reference (`docs/payloads.md`)

> **Master API Registry:** This document specifies the exact request and response schemas, validation rules, HTTP status codes, implementation references, and cURL commands for GymVerse APIs per `PROMPT.md` Section 10.

---

## 📑 Quick Navigation Index

Click on any module or operation to jump directly to its API specification and cURL example:

| # | Module Gateway | Endpoint URL | Auth Scope | Available Operations |
|---|---|---|---|---|
| **1** | [**Platform Administration**](#section-1) | `POST /api/platform-admin` | Platform Admin (`ROLE_PLATFORM_ADMIN`) | • [1.1 Create SaaS Plan](#op-1-1)<br>• [1.2 Catalog Query & Pagination](#op-1-2)<br>• [1.3 Fetch Plan by ID](#op-1-3)<br>• [1.4 Update Plan Availability](#op-1-4)<br>• [1.5 Gym Tenants Directory](#op-1-5) |
| **2** | [**Authentication & Security**](#section-2) | `POST /api/auth` | Public & Master Account | • [2.1 Signup Initiate](#op-2-1)<br>• [2.2 Signup Verify OTP](#op-2-2)<br>• [2.3 Signup Complete](#op-2-3)<br>• [2.4 Password Login](#op-2-4)<br>• [2.5 Login OTP Initiate](#op-2-5)<br>• [2.6 Login OTP Verify](#op-2-6)<br>• [2.7 Token Refresh](#op-2-7)<br>• [2.8 Forgot Password Initiate](#op-2-8)<br>• [2.9 Forgot Password Verify OTP](#op-2-9)<br>• [2.10 Forgot Password Reset](#op-2-10)<br>• [2.11 Switch Tenant & Token Exchange](#op-2-11) |
| **3** | [**Central User Gateway**](#section-3) | `POST /api/user` | Master User (`MASTER_ACCOUNT`) | • [3.1 Register Gym & Dynamic Provisioning](#op-3-1)<br>• [3.2 Fetch My Tenants Directory](#op-3-2)<br>• [3.3 Fetch Gym by Code (Discovery)](#op-3-3)<br>• [3.4 Submit Join Request](#op-3-4) |
| **4** | [**Tenant Administration**](#section-4) | `POST /api/tenant-admin` | Tenant Admin (`TENANT_ACCOUNT` + `ROLE_TENANT_ADMIN`) | • [4.1 Fetch SaaS Subscription & Entitlements](#op-4-1)<br>• [4.2 Fetch Members Summary](#op-4-2)<br>• [4.3 Fetch Members Directory](#op-4-3)<br>• [4.4 Fetch Member Details](#op-4-4)<br>• [4.5 Fetch Trainers Summary](#op-4-5)<br>• [4.6 Fetch Trainers Address Book](#op-4-6)<br>• [4.7 Fetch Finance Overview](#op-4-7)<br>• [4.8 Fetch Expense Transactions](#op-4-8)<br>• [4.9 Create Expense](#op-4-9)<br>• [4.10 Fetch Plans Summary](#op-4-10)<br>• [4.11 Fetch Plan Filter Options](#op-4-11)<br>• [4.12 Fetch Plans Catalog](#op-4-12)<br>• [4.13 Create Membership Plan](#op-4-13)<br>• [4.14 Update Plan Availability](#op-4-14)<br>• [4.15 Fetch Join Requests](#op-4-15)<br>• [4.16 Approve Join Request](#op-4-16)<br>• [4.17 Reject Join Request](#op-4-17)<br>• [4.18 Fetch Admin Dashboard](#op-4-18)<br>• [4.19 Fetch Live Roster](#op-4-19) |
| **5** | [**Tenant Member Gateway**](#section-5) | `POST /api/member` | Tenant Member (`TENANT_ACCOUNT` + `ROLE_MEMBER`) | • [5.1 Check In (`CHECK_IN`)](#op-5-1)<br>• [5.2 Check Out (`CHECK_OUT`)](#op-5-2)<br>• [5.3 Auto Check Out (`AUTO_CHECK_OUT`)](#op-5-3)<br>• [5.4 Fetch Attendance History (`FETCH_ATTENDANCE_HISTORY`)](#op-5-4)<br>• [5.5 Search Member (`SEARCH_MEMBER`)](#op-5-5)<br>• [5.6 Send Friend Request (`SEND_FRIEND_REQUEST`)](#op-5-6)<br>• [5.7 Accept Friend Request (`ACCEPT_FRIEND_REQUEST`)](#op-5-7)<br>• [5.8 Reject Friend Request (`REJECT_FRIEND_REQUEST`)](#op-5-8)<br>• [5.9 Remove Friend (`REMOVED_FRIEND`)](#op-5-9)<br>• [5.10 Add Custom Friend Name (`ADD_CUSTOM_NAME`)](#op-5-10)<br>• [5.11 Fetch Friend Requests (`GET_FRIEND_REQUESTS`)](#op-5-11)<br>• [5.12 Friends Dashboard (`GET_MY_FRIENDS`)](#op-5-12)<br>• [5.13 Friend Gym-Together Detail (`GET_FRIEND_DETAIL`)](#op-5-13)<br>• [5.14 Fetch Current Membership (`FETCH_CURRENT_MEMBERSHIP`)](#op-5-14)<br>• [5.15 Request Membership (`REQUEST_MEMBERSHIP`)](#op-5-15)<br>• [5.16 Fetch Plan Catalog (`FETCH_PLANS`)](#op-5-16)<br>• [5.17 Live Attendance WebSocket (`WS /ws`)](#op-5-17) |

---

<a id="section-1"></a>
<a id="platform-admin-module"></a>
## 1. Platform Administration Module (`POST /api/platform-admin`)

<a id="op-1-1"></a>
<a id="create-saas-plan"></a>
### 1.1 Create SaaS Subscription Plan

1. **Feature / Module:** Platform Administration (`platformAdmin`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/platform-admin`
4. **Purpose:** Single command gateway for platform administration, creating a new tiered SaaS subscription plan in the central catalog when `platformAdminRequestType = CREATE_SAAS_PLAN`.
5. **Authentication & Authorization:** 
   - Role: `ROLE_PLATFORM_ADMIN` / `isPlatformAdmin = true` (central token).
   - *(Note: In Phase 2 Epic PA, live token verification is planned for the subsequent Auth Epic; endpoints are currently open for controller testing).*
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <PLATFORM_ADMIN_JWT_TOKEN>` *(when auth is enabled)*
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "platformAdminRequestType": "CREATE_SAAS_PLAN",
     "name": "Enterprise Gold",
     "description": "Full tier gym plan with unlimited members and custom branding",
     "price": 199.99,
     "billingCycle": "MONTHLY",
     "maxMembers": 1000,
     "maxTrainers": 25,
     "analyticsEnabled": true,
     "multiTrainerEnabled": true,
     "customBrandingEnabled": true
   }
   ```
   **Validation Rules:**
   - `platformAdminRequestType`: Enum string, required (`CREATE_SAAS_PLAN`).
   - `name`: String, required, non-blank, max 100 characters. Unique across plans (case-insensitive).
   - `description`: String, optional.
   - `price`: Decimal/BigDecimal, required, non-negative (`>= 0.00`), max 2 decimal places.
   - `billingCycle`: Enum string, required (`MONTHLY`, `QUARTERLY`, `ANNUAL`).
   - `maxMembers`: Integer, required, `>= 1`.
   - `maxTrainers`: Integer, required, `>= 0`.
   - `analyticsEnabled`: Boolean, optional, defaults to `false`.
   - `multiTrainerEnabled`: Boolean, optional, defaults to `false`.
   - `customBrandingEnabled`: Boolean, optional, defaults to `false`.

10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "id": 1,
        "name": "Enterprise Gold",
        "price": 199.99,
        "active": true,
        "message": "SaaS subscription plan created successfully",
        "saasPlan": {
          "id": 1,
          "name": "Enterprise Gold",
          "description": "Full tier gym plan with unlimited members and custom branding",
          "price": 199.99,
          "billingCycle": "MONTHLY",
          "maxMembers": 1000,
          "maxTrainers": 25,
          "analyticsEnabled": true,
          "multiTrainerEnabled": true,
          "customBrandingEnabled": true,
          "active": true
        }
      }
      ```

11. **Error Responses:**
    - **HTTP 400 Bad Request (Validation, Missing RequestType, or Invariant Failure):**
      ```json
      {
        "timestamp": "2026-10-15T16:30:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Price must be a non-negative decimal value",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 409 Conflict (Duplicate Plan Name):**
      ```json
      {
        "timestamp": "2026-10-15T16:30:00Z",
        "status": 409,
        "error": "Conflict",
        "message": "A plan with name 'Enterprise Gold' already exists",
        "path": "/api/platform-admin"
      }
      ```

12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.platformAdmin.controller.PlatformAdminController`
    - **Factory:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactory`
    - **Factory Operation:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactoryOperation`
    - **Operation Service:** `com.company.GymVerse.platformAdmin.service.CreateSaasPlanService`
    - **Validation:** `com.company.GymVerse.platformAdmin.validations.PlatformAdminValidationsImpl`
    - **Mapper:** `com.company.GymVerse.platformAdmin.mapper.SaasPlanMapperImpl`
    - **Request DTO:** `com.company.GymVerse.platformAdmin.request.PlatformAdminRequest`
    - **Response DTO:** `com.company.GymVerse.platformAdmin.response.PlatformAdminResponse` (with nested `SaasPlanResponse`)
    - **Request Type Enum:** `com.company.GymVerse.platformAdmin.util.PlatformAdminRequestType`
    - **Entity:** `com.company.GymVerse.models.central.SaasSubscriptionPlan`
    - **Repository:** `com.company.GymVerse.repositories.central.SaasSubscriptionPlanRepository`
    - **Exception Handler:** `com.company.GymVerse.exceptions.GlobalExceptionHandler`

13. **Business Rules:**
    - Single entry point per module delegates all mutations via `PlatformAdminFactory`.
    - New plans are automatically initialized with `active = true`.
    - Plan names are unique in a case-insensitive manner (`Enterprise Gold` conflicts with `enterprise gold`).
    - Transaction executes under `centralTransactionManager` targeting the central database `GymVerse`.
    - Tenant databases and `TenantDataSourceCache` are never accessed.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/platform-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "platformAdminRequestType": "CREATE_SAAS_PLAN",
       "name": "Enterprise Gold",
       "description": "Full tier gym plan with unlimited members and custom branding",
       "price": 199.99,
       "billingCycle": "MONTHLY",
       "maxMembers": 1000,
       "maxTrainers": 25,
       "analyticsEnabled": true,
       "multiTrainerEnabled": true,
       "customBrandingEnabled": true
     }'
```

---

<a id="op-1-2"></a>
<a id="fetch-all-saas-plans"></a>
### 1.2 Fetch SaaS Subscription Plans Catalog (Dynamic Query & Pagination)

1. **Feature / Module:** Platform Administration (`platformAdmin`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/platform-admin`
4. **Purpose:** Single command gateway query dispatching `FETCH_ALL_SAAS_PLANS`, dynamically filtering, sorting, and paginating SaaS subscription plans via Spring Data JPA Specifications.
5. **Authentication & Authorization:** 
   - Role: `ROLE_PLATFORM_ADMIN` / `isPlatformAdmin = true` (central token).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <PLATFORM_ADMIN_JWT_TOKEN>` *(when auth is enabled)*
7. **Path Parameters:** None
8. **Query Parameters:** None (All query criteria, pagination, and sorting parameters are supplied in the request body).
9. **Request Payload (`application/json`):**
   ```json
   {
     "platformAdminRequestType": "FETCH_ALL_SAAS_PLANS",
     "page": 0,
     "size": 10,
     "sortBy": "price",
     "sortDirection": "asc",
     "planFilter": {
       "active": true,
       "billingCycle": "MONTHLY",
       "name": "Pro",
       "minPrice": 20.00,
       "maxPrice": 100.00
     }
   }
   ```
   *Note: Pagination (`page`, `size`) and sorting (`sortBy`, `sortDirection`) are consolidated strictly at the root level. Domain filter criteria are encapsulated inside `planFilter` (optional).*

   **Validation Rules:**
   - `platformAdminRequestType`: Enum string, required (`FETCH_ALL_SAAS_PLANS`).
   - `page`: Integer, optional, default `0`. Must not be negative (`>= 0`).
   - `size`: Integer, optional, default `10`. Must be between `1` and `100`.
   - `sortBy`: String, optional, default `"id"`. Must match sort whitelist: `[id, name, price, billingCycle, maxMembers, maxTrainers]`.
   - `sortDirection`: String, optional, default `"asc"`. Must be `"asc"` or `"desc"` (case-insensitive).
   - `planFilter`: Object, optional containing:
     - `active`: Boolean, optional (filters active/inactive status).
     - `billingCycle`: Enum string, optional (`MONTHLY`, `QUARTERLY`, `ANNUAL`).
     - `name`: String, optional (case-insensitive partial substring match `%name%`).
     - `minPrice`: Decimal/BigDecimal, optional, non-negative (`>= 0.00`).
     - `maxPrice`: Decimal/BigDecimal, optional, non-negative (`>= 0.00`). `minPrice` must be `<= maxPrice`.

10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "1 SaaS plan(s) retrieved successfully",
        "currentPage": 0,
        "pageSize": 10,
        "totalRecords": 1,
        "totalPages": 1,
        "last": true,
        "plans": [
          {
            "id": 1,
            "name": "Monthly Pro",
            "description": "Professional monthly tier",
            "price": 49.99,
            "billingCycle": "MONTHLY",
            "maxMembers": 100,
            "maxTrainers": 5,
            "analyticsEnabled": true,
            "multiTrainerEnabled": true,
            "customBrandingEnabled": false,
            "active": true
          }
        ],
        "pagedPlans": {
          "content": [
            {
              "id": 1,
              "name": "Monthly Pro",
              "description": "Professional monthly tier",
              "price": 49.99,
              "billingCycle": "MONTHLY",
              "maxMembers": 100,
              "maxTrainers": 5,
              "analyticsEnabled": true,
              "multiTrainerEnabled": true,
              "customBrandingEnabled": false,
              "active": true
            }
          ],
          "page": 0,
          "size": 10,
          "totalElements": 1,
          "totalPages": 1,
          "last": true
        }
      }
      ```

11. **Error Responses:**
    - **HTTP 400 Bad Request — Invalid Sort Field:**
      ```json
      {
        "timestamp": "2026-10-15T12:00:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Invalid sort field: 'secretField'. Allowed fields: [id, name, price, billingCycle, maxMembers, maxTrainers]",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Negative Page Index:**
      ```json
      {
        "timestamp": "2026-10-15T12:00:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Page index must not be negative",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Page Size Out of Bounds:**
      ```json
      {
        "timestamp": "2026-10-15T12:00:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Page size must be between 1 and 100",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Invalid Price Range:**
      ```json
      {
        "timestamp": "2026-10-15T12:00:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "minPrice cannot be greater than maxPrice",
        "path": "/api/platform-admin"
      }
      ```

12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.platformAdmin.controller.PlatformAdminController`
    - **Factory:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactory`
    - **Factory Operation:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactoryOperation`
    - **Operation Service:** `com.company.GymVerse.platformAdmin.service.GetAllSaasPlansService`
    - **JPA Specification:** `com.company.GymVerse.platformAdmin.specifications.SaasPlanSpecification`
    - **Validation:** `com.company.GymVerse.platformAdmin.validations.PlatformAdminValidationsImpl`
    - **Mapper:** `com.company.GymVerse.platformAdmin.mapper.SaasPlanMapperImpl`
    - **Request DTO:** `com.company.GymVerse.platformAdmin.request.PlatformAdminRequest` / `SaasPlanFilterRequest`
    - **Response DTO:** `com.company.GymVerse.platformAdmin.response.PlatformAdminResponse` (with nested `PagedResponse<SaasPlanResponse>`)
    - **Request Type Enum:** `com.company.GymVerse.platformAdmin.util.PlatformAdminRequestType.FETCH_ALL_SAAS_PLANS`
    - **Entity:** `com.company.GymVerse.models.central.SaasSubscriptionPlan`
    - **Repository:** `com.company.GymVerse.repositories.central.SaasSubscriptionPlanRepository`
    - **Exception Handler:** `com.company.GymVerse.exceptions.GlobalExceptionHandler`

13. **Business Rules:**
    - Dynamic query execution happens entirely in MySQL via JPA `Specification` and `CriteriaBuilder`.
    - In-memory post-filtering is strictly forbidden.
    - Sort parameters are validated against an explicit whitelist to prevent property traversal attacks.
    - Read transactions execute under `centralTransactionManager` with `readOnly = true`.
    - When no records match, an empty list with `totalRecords = 0`, `totalPages = 0`, `last = true` is returned with HTTP 200 OK.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/platform-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "platformAdminRequestType": "FETCH_ALL_SAAS_PLANS",
       "page": 0,
       "size": 10,
       "sortBy": "price",
       "sortDirection": "asc",
       "planFilter": {
         "active": true,
         "billingCycle": "MONTHLY",
         "minPrice": 10.00,
         "maxPrice": 100.00
       }
     }'
```

---

<a id="op-1-3"></a>
<a id="fetch-saas-plan-by-id"></a>
### 1.3 Fetch Single SaaS Subscription Plan by ID

1. **Feature / Module:** Platform Administration (`platformAdmin`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/platform-admin`
4. **Purpose:** Single command gateway operation retrieving the complete domain details of an individual SaaS subscription plan by its identifier (`FETCH_SAAS_PLAN_BY_ID`).
5. **Authentication & Authorization:** 
   - Role: `ROLE_PLATFORM_ADMIN` / `isPlatformAdmin = true` (central token).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <PLATFORM_ADMIN_JWT_TOKEN>` *(when auth is enabled)*
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "platformAdminRequestType": "FETCH_SAAS_PLAN_BY_ID",
     "planId": 5
   }
   ```
   **Validation Rules:**
   - `platformAdminRequestType`: Enum string, required (`FETCH_SAAS_PLAN_BY_ID`).
   - `planId`: Long, required. Must be a positive integer (`> 0`).

10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "SaaS subscription plan retrieved successfully",
        "planId": 5,
        "id": 5,
        "name": "Growth Tier",
        "price": 79.50,
        "active": true,
        "saasPlan": {
          "id": 5,
          "name": "Growth Tier",
          "description": "Mid-market gym growth tier with analytics",
          "price": 79.50,
          "billingCycle": "MONTHLY",
          "maxMembers": 300,
          "maxTrainers": 8,
          "analyticsEnabled": true,
          "multiTrainerEnabled": true,
          "customBrandingEnabled": false,
          "active": true
        }
      }
      ```

11. **Error Responses:**
    - **HTTP 400 Bad Request — Missing Plan ID:**
      ```json
      {
        "timestamp": "2026-10-15T12:30:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Plan ID is required",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Non-Positive Plan ID:**
      ```json
      {
        "timestamp": "2026-10-15T12:30:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Plan ID must be a positive number",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 404 Not Found — Resource Does Not Exist:**
      ```json
      {
        "timestamp": "2026-10-15T12:30:00Z",
        "status": 404,
        "error": "Not Found",
        "message": "SaasSubscriptionPlan not found with id: 999999",
        "path": "/api/platform-admin"
      }
      ```

12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.platformAdmin.controller.PlatformAdminController`
    - **Factory:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactory`
    - **Factory Operation:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactoryOperation`
    - **Operation Service:** `com.company.GymVerse.platformAdmin.service.GetSaasPlanByIdService`
    - **Validation:** `com.company.GymVerse.platformAdmin.validations.PlatformAdminValidationsImpl`
    - **Mapper:** `com.company.GymVerse.platformAdmin.mapper.SaasPlanMapperImpl`
    - **Request DTO:** `com.company.GymVerse.platformAdmin.request.PlatformAdminRequest`
    - **Response DTO:** `com.company.GymVerse.platformAdmin.response.PlatformAdminResponse` (with nested `SaasPlanResponse`)
    - **Request Type Enum:** `com.company.GymVerse.platformAdmin.util.PlatformAdminRequestType.FETCH_SAAS_PLAN_BY_ID`
    - **Entity:** `com.company.GymVerse.models.central.SaasSubscriptionPlan`
    - **Repository:** `com.company.GymVerse.repositories.central.SaasSubscriptionPlanRepository`
    - **Exception Handler:** `com.company.GymVerse.exceptions.GlobalExceptionHandler`

13. **Business Rules:**
    - Single entry point per module delegates lookup via `PlatformAdminFactory`.
    - If the plan is present, returns full configuration in both scalar fields and nested `saasPlan`.
    - If the plan does not exist, throws domain `ResourceNotFoundException`, mapped to HTTP 404.
    - Transaction executes under `centralTransactionManager` with `readOnly = true`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/platform-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "platformAdminRequestType": "FETCH_SAAS_PLAN_BY_ID",
       "planId": 5
     }'
```

---

<a id="op-1-4"></a>
<a id="update-plan-availability"></a>
### 1.4 Update SaaS Subscription Plan Availability (Activation / Deactivation)

1. **Feature / Module:** Platform Administration (`platformAdmin`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/platform-admin`
4. **Purpose:** Single command gateway operation to surgically activate or deactivate a SaaS subscription plan's availability (`UPDATE_PLAN_AVAILABILITY`) without altering prices, capacity limits, or entitlements.
5. **Authentication & Authorization:** 
   - Role: `ROLE_PLATFORM_ADMIN` / `isPlatformAdmin = true` (central token).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <PLATFORM_ADMIN_JWT_TOKEN>` *(when auth is enabled)*
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "platformAdminRequestType": "UPDATE_PLAN_AVAILABILITY",
     "planId": 3,
     "active": false
   }
   ```
   *Note: Can also be passed as a nested object using `"planAvailability": { "planId": 3, "active": false }`.*

   **Validation Rules:**
   - `platformAdminRequestType`: Enum string, required (`UPDATE_PLAN_AVAILABILITY`).
   - `planId`: Long, required. Must be a positive integer (`> 0`).
   - `active`: Boolean, required (`true` or `false`). Cannot be null.

10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "SaaS subscription plan availability updated to: INACTIVE",
        "planId": 3,
        "id": 3,
        "name": "Summer Special",
        "price": 49.99,
        "active": false,
        "saasPlan": {
          "id": 3,
          "name": "Summer Special",
          "description": "Seasonal promotional tier",
          "price": 49.99,
          "billingCycle": "MONTHLY",
          "maxMembers": 50,
          "maxTrainers": 2,
          "analyticsEnabled": false,
          "multiTrainerEnabled": false,
          "customBrandingEnabled": false,
          "active": false
        }
      }
      ```

11. **Error Responses:**
    - **HTTP 400 Bad Request — Missing Active Status:**
      ```json
      {
        "timestamp": "2026-10-15T12:40:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Plan availability status must be specified as true or false",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Missing Plan ID:**
      ```json
      {
        "timestamp": "2026-10-15T12:40:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Plan ID is required",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Non-Positive Plan ID:**
      ```json
      {
        "timestamp": "2026-10-15T12:40:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Plan ID must be a positive number",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 404 Not Found — Plan Does Not Exist:**
      ```json
      {
        "timestamp": "2026-10-15T12:40:00Z",
        "status": 404,
        "error": "Not Found",
        "message": "SaasSubscriptionPlan not found with id: 8888",
        "path": "/api/platform-admin"
      }
      ```

12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.platformAdmin.controller.PlatformAdminController`
    - **Factory:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactory`
    - **Factory Operation:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactoryOperation`
    - **Operation Service:** `com.company.GymVerse.platformAdmin.service.UpdatePlanAvailabilityService`
    - **Validation:** `com.company.GymVerse.platformAdmin.validations.PlatformAdminValidationsImpl`
    - **Mapper:** `com.company.GymVerse.platformAdmin.mapper.SaasPlanMapperImpl`
    - **Request DTO:** `com.company.GymVerse.platformAdmin.request.PlatformAdminRequest` / `UpdatePlanAvailabilityRequest`
    - **Response DTO:** `com.company.GymVerse.platformAdmin.response.PlatformAdminResponse` (with nested `SaasPlanResponse`)
    - **Request Type Enum:** `com.company.GymVerse.platformAdmin.util.PlatformAdminRequestType.UPDATE_PLAN_AVAILABILITY`
    - **Entity:** `com.company.GymVerse.models.central.SaasSubscriptionPlan`
    - **Repository:** `com.company.GymVerse.repositories.central.SaasSubscriptionPlanRepository`
    - **Exception Handler:** `com.company.GymVerse.exceptions.GlobalExceptionHandler`

13. **Business Rules:**
    - Critical Immutability Invariant: Mutates *only* the `active` column. Prices, billing cycles, capacity limits, and entitlements are strictly untouched to prevent corruption of existing gym tenant subscriptions.
    - Soft-Retirement: Obsolete plans are deactivated (`active = false`) rather than hard-deleted from the database, preserving referential integrity with `gym_subscriptions`.
    - Inactive plans are automatically excluded from tenant-facing registration catalogs (`findByActiveTrue()`).
    - Transaction executes under `centralTransactionManager` targeting the central database `GymVerse`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/platform-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "platformAdminRequestType": "UPDATE_PLAN_AVAILABILITY",
       "planId": 3,
       "active": false
     }'
```

---

<a id="op-1-5"></a>
<a id="fetch-all-gym-tenants"></a>
### 1.5 Registered Gym Tenants Directory Retrieval

1. **Feature / Module:** Platform Administration (`platformAdmin`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/platform-admin`
4. **Purpose:** Single command gateway query retrieving a filtered, sorted, and paginated directory of all registered gym tenants from the central database (`gym_tenants`) when `platformAdminRequestType = FETCH_ALL_GYM_TENANTS`.
5. **Authentication & Authorization:**
   - Role: `ROLE_PLATFORM_ADMIN` / `isPlatformAdmin = true` (central token).
   - *(Note: In Phase 2 Epic PA, live token verification is planned for the subsequent Auth Epic; endpoints are currently open for controller testing).*
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <PLATFORM_ADMIN_JWT_TOKEN>` *(when auth is enabled)*
7. **Path Parameters:** None
8. **Query Parameters:** None (All filters supplied in JSON body per single gateway standard)
9. **Request Payload (`application/json`):**
   ```json
   {
     "platformAdminRequestType": "FETCH_ALL_GYM_TENANTS",
     "page": 0,
     "size": 10,
     "sortBy": "registeredAt",
     "sortDirection": "desc",
     "tenantFilter": {
       "status": "ACTIVE",
       "city": "Austin",
       "gymName": "Iron",
       "gymCode": "IR"
     }
   }
   ```
   *Note: Pagination (`page`, `size`) and sorting (`sortBy`, `sortDirection`) are consolidated strictly at the root level. Domain filter criteria are encapsulated inside `tenantFilter` (optional).*

   **Validation Rules:**
   - `platformAdminRequestType`: Enum string, required (`FETCH_ALL_GYM_TENANTS`).
   - `page`: Integer, optional. Defaults to `0`. Must be `>= 0`.
   - `size`: Integer, optional. Defaults to `10`. Must be between `1` and `100`.
   - `sortBy`: String, optional. Defaults to `"registeredAt"`. Whitelist-guarded to allowed entity properties: `["id", "gymName", "gymCode", "city", "status", "registeredAt"]`.
   - `sortDirection`: String, optional. Defaults to `"desc"`. Allowed values: `["asc", "desc"]` (case-insensitive).
   - `tenantFilter`: Object, optional containing:
     - `status`: Enum string, optional (`ACTIVE`, `SUSPENDED`, `INACTIVE`).
     - `city`: String, optional. Evaluated as case-insensitive partial match (`%city%`).
     - `gymName`: String, optional. Evaluated as case-insensitive partial match (`%gymName%`).
     - `gymCode`: String, optional. Evaluated as case-insensitive prefix match (`gymCode%`).

10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "1 gym tenant(s) retrieved successfully",
        "tenants": [
          {
            "id": 1,
            "gymName": "Iron Fitness",
            "contactEmail": "admin@ironfitness.com",
            "phoneNumber": "+1-512-555-0199",
            "address": "100 Muscle Way",
            "city": "Austin",
            "logoUrl": "https://assets.ironfitness.com/logo.png",
            "gymCode": "IRONFIT",
            "dbName": "gym_db_1",
            "status": "ACTIVE",
            "registeredAt": "2026-10-15T10:00:00Z",
            "suspendedAt": null,
            "suspensionReason": null
          }
        ],
        "pagedTenants": {
          "content": [
            {
              "id": 1,
              "gymName": "Iron Fitness",
              "contactEmail": "admin@ironfitness.com",
              "phoneNumber": "+1-512-555-0199",
              "address": "100 Muscle Way",
              "city": "Austin",
              "logoUrl": "https://assets.ironfitness.com/logo.png",
              "gymCode": "IRONFIT",
              "dbName": "gym_db_1",
              "status": "ACTIVE",
              "registeredAt": "2026-10-15T10:00:00Z"
            }
          ],
          "page": 0,
          "size": 10,
          "totalElements": 1,
          "totalPages": 1,
          "last": true
        },
        "currentPage": 0,
        "pageSize": 10,
        "totalRecords": 1,
        "totalPages": 1,
        "last": true
      }
      ```

11. **Error Responses:**
    - **HTTP 400 Bad Request — Invalid Sort Property:**
      ```json
      {
        "timestamp": "2026-10-15T18:20:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Invalid sort field: 'contactEmail'. Allowed fields: [id, gymName, gymCode, city, status, registeredAt]",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Invalid Sort Direction:**
      ```json
      {
        "timestamp": "2026-10-15T18:20:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Invalid sort direction: 'down'. Allowed values: [asc, desc]",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Negative Page Index:**
      ```json
      {
        "timestamp": "2026-10-15T18:20:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Page index must not be negative",
        "path": "/api/platform-admin"
      }
      ```
    - **HTTP 400 Bad Request — Out of Bounds Page Size:**
      ```json
      {
        "timestamp": "2026-10-15T18:20:00Z",
        "status": 400,
        "error": "Bad Request",
        "message": "Page size must be between 1 and 100",
        "path": "/api/platform-admin"
      }
      ```

12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.platformAdmin.controller.PlatformAdminController`
    - **Factory:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactory`
    - **Factory Operation:** `com.company.GymVerse.platformAdmin.factory.PlatformAdminFactoryOperation`
    - **Operation Service:** `com.company.GymVerse.platformAdmin.service.GetGymTenantsService`
    - **Specification:** `com.company.GymVerse.platformAdmin.specifications.GymTenantSpecification`
    - **Validation:** `com.company.GymVerse.platformAdmin.validations.PlatformAdminValidationsImpl`
    - **Mapper:** `com.company.GymVerse.platformAdmin.mapper.GymTenantSummaryMapperImpl`
    - **Request DTO:** `com.company.GymVerse.platformAdmin.request.PlatformAdminRequest` / `GymTenantFilterRequest`
    - **Response DTO:** `com.company.GymVerse.platformAdmin.response.PlatformAdminResponse` / `GymTenantSummaryResponse` / `PagedResponse`
    - **Request Type Enum:** `com.company.GymVerse.platformAdmin.util.PlatformAdminRequestType.FETCH_ALL_GYM_TENANTS`
    - **Entity:** `com.company.GymVerse.models.central.GymTenant`
    - **Repository:** `com.company.GymVerse.repositories.central.GymTenantRepository`
    - **Exception Handler:** `com.company.GymVerse.exceptions.GlobalExceptionHandler`

13. **Business Rules:**
    - Zero Tenant Routing Invariant: Executes exclusively under `centralTransactionManager` (`readOnly = true`) against the central database (`gym_tenants`). Never accesses `TenantContext` or tenant databases.
    - SQL Pushdown: All filtering, sorting, and pagination execute strictly inside MySQL via Spring Data JPA Specifications (`JpaSpecificationExecutor<GymTenant>`). No in-memory filtering.
    - Security Property Whitelist: Client sort parameter is verified against `[id, gymName, gymCode, city, status, registeredAt]` to eliminate property path traversal and SQL injection vulnerabilities.
    - Default Sorting: Registered gym tenants are ordered by `registeredAt` descending by default to surface newly onboarded gyms first.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/platform-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "platformAdminRequestType": "FETCH_ALL_GYM_TENANTS",
       "page": 0,
       "size": 10,
       "sortBy": "registeredAt",
       "sortDirection": "desc",
       "tenantFilter": {
         "status": "ACTIVE",
         "city": "Austin"
       }
     }'
```


---

<a id="section-2"></a>
<a id="auth-module"></a>
## 2. Authentication & Security Module (`POST /api/auth`)

<a id="op-2-1"></a>
<a id="signup-initiate"></a>
### 2.1 Signup Initiate (`SIGNUP_INITIATE`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 1 of Master user registration. Validates email and name constraints, verifies that the email is not already registered, caches pending profile, and asynchronously dispatches a 6-digit OTP code to the user's email address via Kafka.
5. **Authentication & Authorization:** Public access (`permitAll()`). No token required.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "SIGNUP_INITIATE",
     "signupRequest": {
       "email": "alex.walker@example.com",
       "firstName": "Alex",
       "lastName": "Walker",
       "phoneNumber": "+15551234567"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`SIGNUP_INITIATE`).
   - `email`: Required, valid RFC 5322 format. Must not exist in central `user_accounts`.
   - `firstName`: Required, 2–50 characters.
   - `lastName`: Required, 2–50 characters.
   - `phoneNumber`: Optional, valid E.164 phone format (7–20 digits).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Verification OTP has been sent to your email"
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Validation failure on name, email format, or missing request type.
    - `409 Conflict`: Email is already registered in central `user_accounts`.
    - `429 Too Many Requests`: Resend cooldown active (60 seconds).
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.SignupInitiateService`
    - **Request DTO:** `com.company.GymVerse.auth.request.AuthRequest` / `SignupRequest`
    - **Response DTO:** `com.company.GymVerse.auth.response.AuthResponse`
    - **Event:** `com.company.GymVerse.messaging.kafka.events.OtpEmailEvent`
13. **Business Rules:**
    - Cooldown Rate Limiting: 60-second minimum cooldown before another OTP can be requested for the same email.
    - Pending Profile Caching: Basic profile details cached in Redis for 15 minutes (`gymverse:signup:pending:{email}`).

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "SIGNUP_INITIATE",
       "signupRequest": {
         "email": "alex.walker@example.com",
         "firstName": "Alex",
         "lastName": "Walker",
         "phoneNumber": "+15551234567"
       }
     }'
```

---

<a id="op-2-2"></a>
<a id="signup-verify"></a>
### 2.2 Signup Verify OTP (`SIGNUP_VERIFY`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 2 of Master user registration. Validates submitted 6-digit OTP against Redis. On match, establishes a 15-minute verified token state in Redis.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "SIGNUP_VERIFY",
     "signupRequest": {
       "email": "alex.walker@example.com",
       "otp": "482910"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`SIGNUP_VERIFY`).
   - `email`: Required, valid RFC 5322 email.
   - `otp`: Required, exactly 6 numeric digits.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Email successfully verified. Please submit your password to complete registration."
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Invalid OTP code (reports remaining attempts), expired OTP, or attempts exceeded lockout.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.SignupVerifyService`
    - **Service:** `com.company.GymVerse.otp.service.OtpService`
13. **Business Rules:**
    - 5 Max Attempts: After 5 incorrect attempts, OTP is permanently evicted from Redis.
    - Verified State: On successful verification, writes `gymverse:otp:verified:SIGNUP:{email}` with 15m TTL.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "SIGNUP_VERIFY",
       "signupRequest": {
         "email": "alex.walker@example.com",
         "otp": "482910"
       }
     }'
```

---

<a id="op-2-3"></a>
<a id="signup-complete"></a>
### 2.3 Signup Complete (`SIGNUP_COMPLETE`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 3 of Master user registration. Validates verified email state, enforces password complexity, encodes password via BCrypt, provisions central `UserAccount` record, consumes verified OTP token, and issues initial `MASTER_ACCOUNT` JWT access and refresh tokens.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "SIGNUP_COMPLETE",
     "signupRequest": {
       "email": "alex.walker@example.com",
       "password": "SecurePassword#2026",
       "firstName": "Alex",
       "lastName": "Walker",
       "phoneNumber": "+15551234567"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`SIGNUP_COMPLETE`).
   - `email`: Required, valid RFC 5322 email.
   - `password`: Required, min 8 chars, max 100 chars, containing at least 1 uppercase, 1 lowercase, 1 number, and 1 special symbol.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Account registration completed successfully",
        "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
        "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
        "user": {
          "id": 10,
          "email": "alex.walker@example.com",
          "firstName": "Alex",
          "lastName": "Walker",
          "phoneNumber": "+15551234567",
          "status": "ACTIVE"
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Email not verified, weak password, or missing required fields.
    - `409 Conflict`: Account already exists.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.SignupCompleteService`
    - **Security:** `com.company.GymVerse.security.jwt.JwtUtil`
13. **Business Rules:**
    - Central Transaction: Executes under `centralTransactionManager` persisting to `user_accounts`.
    - Privilege Escalation Guard: `isPlatformAdmin` strictly set to `false`.
    - Single-Use Verification: Consumes verified token state from Redis upon account creation.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "SIGNUP_COMPLETE",
       "signupRequest": {
         "email": "alex.walker@example.com",
         "password": "SecurePassword#2026",
         "firstName": "Alex",
         "lastName": "Walker",
         "phoneNumber": "+15551234567"
       }
     }'
```

---

<a id="op-2-4"></a>
<a id="login-password"></a>
### 2.4 Password Login (`LOGIN_PASSWORD`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Authenticates existing Master DB user via email and password using Spring Security `AuthenticationManager`, enforces account active status check, and issues `MASTER_ACCOUNT` access and refresh tokens.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "LOGIN_PASSWORD",
     "loginRequest": {
       "email": "alex.walker@example.com",
       "password": "SecurePassword#2026"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`LOGIN_PASSWORD`).
   - `email`: Required, valid RFC 5322 email.
   - `password`: Required, non-blank string.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Login successful",
        "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
        "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
        "user": {
          "id": 10,
          "email": "alex.walker@example.com",
          "firstName": "Alex",
          "lastName": "Walker",
          "phoneNumber": "+15551234567",
          "status": "ACTIVE"
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Account is suspended or inactive (`status != ACTIVE`).
    - `401 Unauthorized`: Bad credentials (incorrect email or password).
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.LoginPasswordService`
    - **Security:** `org.springframework.security.authentication.AuthenticationManager`
13. **Business Rules:**
    - Inactive Account Guard: Suspended or deactivated accounts are blocked from generating tokens.
    - Token Claims: Embeds `sub: <userId>`, `tokenType: MASTER_ACCOUNT`, `type: ACCESS` / `REFRESH`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "LOGIN_PASSWORD",
       "loginRequest": {
         "email": "alex.walker@example.com",
         "password": "SecurePassword#2026"
       }
     }'
```

---

<a id="op-2-5"></a>
<a id="login-otp-initiate"></a>
### 2.5 Passwordless Login OTP Initiate (`LOGIN_OTP_INITIATE`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 1 of passwordless OTP login. Verifies registered active account existence, and dispatches a 6-digit OTP code to the registered email via Kafka.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "LOGIN_OTP_INITIATE",
     "loginRequest": {
       "email": "alex.walker@example.com"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`LOGIN_OTP_INITIATE`).
   - `email`: Required, valid RFC 5322 email.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Login verification OTP sent to your email"
      }
      ```
11. **Error Responses:**
    - `404 Not Found`: No registered account found with provided email.
    - `400 Bad Request`: Account suspended or inactive.
    - `429 Too Many Requests`: 60s resend cooldown active.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.LoginOtpInitiateService`
13. **Business Rules:**
    - Cooldown Rate Limiting: 60-second cooldown enforced between dispatch requests.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "LOGIN_OTP_INITIATE",
       "loginRequest": {
         "email": "alex.walker@example.com"
       }
     }'
```

---

<a id="op-2-6"></a>
<a id="login-otp-verify"></a>
### 2.6 Passwordless Login OTP Verify (`LOGIN_OTP_VERIFY`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 2 of passwordless OTP login. Validates submitted OTP against Redis, consumes verified token state, and issues `MASTER_ACCOUNT` access and refresh tokens.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "LOGIN_OTP_VERIFY",
     "loginRequest": {
       "email": "alex.walker@example.com",
       "otp": "951234"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`LOGIN_OTP_VERIFY`).
   - `email`: Required, valid RFC 5322 email.
   - `otp`: Required, exactly 6 numeric digits.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Login successful",
        "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
        "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
        "user": {
          "id": 10,
          "email": "alex.walker@example.com",
          "firstName": "Alex",
          "lastName": "Walker",
          "phoneNumber": "+15551234567",
          "status": "ACTIVE"
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Invalid OTP (reports remaining attempts), expired OTP, or attempts exceeded lockout.
    - `404 Not Found`: Account not found.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.LoginOtpVerifyService`
13. **Business Rules:**
    - Single-Use Verification: Consumes verified token state from Redis immediately after issuing JWTs.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "LOGIN_OTP_VERIFY",
       "loginRequest": {
         "email": "alex.walker@example.com",
         "otp": "951234"
       }
     }'
```

---

<a id="op-2-7"></a>
<a id="refresh-token"></a>
### 2.7 Token Refresh (`REFRESH_TOKEN`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Renews an expired access token using a valid `MASTER_ACCOUNT` refresh token. Validates signature, expiry, token type, and account status, and rotates tokens.
5. **Authentication & Authorization:** Public access (`permitAll()`). Requires valid refresh token in payload.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "REFRESH_TOKEN",
     "loginRequest": {
       "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`REFRESH_TOKEN`).
   - `refreshToken`: Required, non-blank string. Must be a valid JJWT with claims `type: REFRESH` and `tokenType: MASTER_ACCOUNT`.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Token refreshed successfully",
        "accessToken": "eyJhbGciOiJIUzI1NiJ9.newAccess...",
        "refreshToken": "eyJhbGciOiJIUzI1NiJ9.newRefresh...",
        "user": {
          "id": 10,
          "email": "alex.walker@example.com",
          "firstName": "Alex",
          "lastName": "Walker",
          "phoneNumber": "+15551234567",
          "status": "ACTIVE"
        }
      }
      ```
11. **Error Responses:**
    - `401 Unauthorized`: Token is not a refresh token, expired, tampered, or mismatched token type.
    - `400 Bad Request`: Associated user account is suspended or inactive.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.RefreshTokenService`
    - **Security:** `com.company.GymVerse.security.jwt.JwtUtil`
13. **Business Rules:**
    - Strict Token Type Guard: Reject access tokens passed in as refresh tokens.
    - Account Active Check: Verify user account is active in central DB before reissuing tokens.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "REFRESH_TOKEN",
       "loginRequest": {
         "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
       }
     }'
```

---

<a id="op-2-8"></a>
<a id="forgot-password-initiate"></a>
### 2.8 Forgot Password Initiate (`FORGOT_PASSWORD_INITIATE`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 1 of password recovery. Validates registered active account existence, and dispatches a password recovery OTP code via Kafka.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "FORGOT_PASSWORD_INITIATE",
     "forgotPasswordRequest": {
       "email": "alex.walker@example.com"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`FORGOT_PASSWORD_INITIATE`).
   - `email`: Required, valid RFC 5322 email.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Password reset OTP has been sent to your email"
      }
      ```
11. **Error Responses:**
    - `404 Not Found`: No account registered with provided email.
    - `400 Bad Request`: Account is suspended or inactive.
    - `429 Too Many Requests`: 60s resend cooldown active.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.ForgotPasswordInitiateService`
13. **Business Rules:**
    - 60s Cooldown: Rate limiting enforced via Redis cooldown key.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "FORGOT_PASSWORD_INITIATE",
       "forgotPasswordRequest": {
         "email": "alex.walker@example.com"
       }
     }'
```

---

<a id="op-2-9"></a>
<a id="forgot-password-verify"></a>
### 2.9 Forgot Password Verify OTP (`FORGOT_PASSWORD_VERIFY`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 2 of password recovery. Validates submitted recovery OTP against Redis. On match, establishes 15-minute verified token state in Redis.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "FORGOT_PASSWORD_VERIFY",
     "forgotPasswordRequest": {
       "email": "alex.walker@example.com",
       "otp": "773120"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`FORGOT_PASSWORD_VERIFY`).
   - `email`: Required, valid RFC 5322 email.
   - `otp`: Required, exactly 6 numeric digits.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "OTP verified successfully. Please submit your new password."
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Invalid OTP code (reports remaining attempts), expired OTP, or attempts exceeded lockout.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.ForgotPasswordVerifyService`
13. **Business Rules:**
    - Verified State: Writes `gymverse:otp:verified:FORGOT_PASSWORD:{email}` with 15m TTL on success.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "FORGOT_PASSWORD_VERIFY",
       "forgotPasswordRequest": {
         "email": "alex.walker@example.com",
         "otp": "773120"
       }
     }'
```

---

<a id="op-2-10"></a>
<a id="forgot-password-reset"></a>
### 2.10 Forgot Password Reset (`FORGOT_PASSWORD_RESET`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Step 3 of password recovery. Validates presence of active verified OTP token state in Redis, validates new password complexity, encodes password via BCrypt, updates `user_accounts` record under `centralTransactionManager`, and consumes verified OTP state.
5. **Authentication & Authorization:** Public access (`permitAll()`).
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "FORGOT_PASSWORD_RESET",
     "forgotPasswordRequest": {
       "email": "alex.walker@example.com",
       "newPassword": "NewSecurePassword#2026"
     }
   }
   ```
   **Validation Rules:**
   - `authRequestType`: Required enum string (`FORGOT_PASSWORD_RESET`).
   - `email`: Required, valid RFC 5322 email.
   - `newPassword`: Required, min 8 chars, max 100 chars, containing at least 1 uppercase, 1 lowercase, 1 number, and 1 special symbol.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Password reset successfully. Please login with your new credentials."
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: OTP not verified, expired, or weak new password.
    - `404 Not Found`: Account not found.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Factory Operation:** `com.company.GymVerse.auth.service.ForgotPasswordResetService`
    - **Repository:** `com.company.GymVerse.repositories.central.UserAccountRepository`
13. **Business Rules:**
    - Central Transaction: Executes under `centralTransactionManager`.
    - Single-Use Consumption: Deletes verified OTP state from Redis upon password reset completion.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -d '{
       "authRequestType": "FORGOT_PASSWORD_RESET",
       "forgotPasswordRequest": {
         "email": "alex.walker@example.com",
         "newPassword": "NewSecurePassword#2026"
       }
     }'
```

<a id="op-2-11"></a>
<a id="switch-tenant"></a>
### 2.11 Tenant Switching & Token Exchange (`SWITCH_TENANT`)

1. **Feature / Module:** Authentication & Core Security (`auth`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/auth`
4. **Purpose:** Authenticated token exchange airlock bridge trading an active `MASTER_ACCOUNT` token for a scoped `TENANT_ACCOUNT` token pair bound to an isolated tenant database.
5. **Authentication & Authorization:** Requires authenticated caller with `MASTER_ACCOUNT` JWT Bearer token.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <MASTER_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "authRequestType": "SWITCH_TENANT",
     "switchTenantRequest": {
       "gymTenantId": 101,
       "gymCode": "OLYMPUS-01",
       "role": "TENANT_ADMIN"
     }
   }
   ```
   *Note: Either `gymTenantId` or `gymCode` must be provided. `role` is optional if user holds only one role in the gym, but required if user holds multiple roles.*
   **Validation Rules:**
   - `authRequestType`: Required enum string (`SWITCH_TENANT`).
   - `gymTenantId` or `gymCode`: At least one target identifier must be non-null and non-blank.
   - `role`: Optional enum (`TENANT_ADMIN`, `MEMBER`, `TRAINER`, `STAFF`). Required if user holds multiple associations in the gym.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Tenant switch successful. Scoped tokens issued for gym: Olympus Fitness",
        "accessToken": "<TENANT_SCOPED_ACCESS_TOKEN>",
        "refreshToken": "<TENANT_SCOPED_REFRESH_TOKEN>",
        "switchTenantResponse": {
          "tenantAccessToken": "<TENANT_SCOPED_ACCESS_TOKEN>",
          "tenantRefreshToken": "<TENANT_SCOPED_REFRESH_TOKEN>",
          "tenantId": 101,
          "gymCode": "OLYMPUS-01",
          "gymName": "Olympus Fitness",
          "tenantDbName": "gymverse_tenant_olympus_fitness_100201",
          "role": "TENANT_ADMIN",
          "adminAuthority": "PRIMARY"
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Missing both `gymTenantId` and `gymCode`, conflicting `gymTenantId` and `gymCode`, or user holds multiple roles in gym and `role` parameter was omitted.
    - `401 Unauthorized`: Missing or invalid Master Bearer token, or tenant-scoped token used.
    - `403 Forbidden`: Gym tenant is not active (`SUSPENDED`/`INACTIVE`) or user's gym membership is not active (`SUSPENDED`/`PENDING`/`REVOKED`).
    - `404 Not Found`: Gym tenant does not exist or user has no association with the target gym / does not hold requested role.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.auth.controller.AuthController`
    - **Operation Bean:** `com.company.GymVerse.auth.service.SwitchTenantService`
    - **Token Engine:** `com.company.GymVerse.security.jwt.JwtUtil`

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/auth" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <MASTER_ACCESS_TOKEN>" \
     -d '{
       "authRequestType": "SWITCH_TENANT",
       "switchTenantRequest": {
         "gymCode": "OLYMPUS-01"
       }
     }'
```

---

<a id="section-3"></a>
<a id="user-module"></a>
## 3. Central User Gateway Module (`POST /api/user`)

<a id="op-3-1"></a>
<a id="register-gym"></a>
### 3.1 Register Gym (`REGISTER_GYM`)

1. **Operation Name:** Register Gym & Dynamic Database Provisioning
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `/api/user`
4. **Purpose:** Central Master User single-endpoint command gateway operation for onboarding a new gym tenant. Dynamically provisions an isolated physical MySQL database, runs tenant Flyway schema migrations, seeds the initial tenant administrator profile (with `central_user_id` and zero passwords in tenant DB), activates a 14-day free SaaS trial subscription, and immediately issues tenant-scoped access and refresh tokens.
5. **Authentication & Authorization:** Requires authenticated caller with `MASTER_ACCOUNT` JWT Bearer token.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <MASTER_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "userRequestType": "REGISTER_GYM",
     "registerGymRequest": {
       "gymName": "Olympus Fitness",
       "contactEmail": "contact@olympus.com",
       "phoneNumber": "+1555987654",
       "address": "500 Pantheon Way",
       "city": "Athens",
       "logoUrl": "https://cdn.gymverse.com/logos/olympus.png",
       "latitude": 37.9838,
       "longitude": 23.7275,
       "radius": 200.0,
       "openingTime": "06:00:00",
       "closingTime": "22:00:00",
       "autoCheckoutTime": "22:30:00",
       "timeZone": "Europe/Athens",
       "customGymCode": "OLYMPUS-01"
     }
   }
   ```
   **Validation Rules:**
   - `userRequestType`: Required enum string (`REGISTER_GYM`).
   - `gymName`: Required string, non-blank, max 200 chars.
   - `address`: Required string, non-blank.
   - `city`: Required string, non-blank, max 100 chars.
   - `customGymCode`: Optional string, 4 to 10 alphanumeric/hyphen characters, must be unique across all tenants if provided.
   - `latitude`: Optional decimal, must be between -90 and 90.
   - `longitude`: Optional decimal, must be between -180 and 180.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Gym registered successfully and 14-day free trial activated",
        "tenantId": 101,
        "gymCode": "OLYMPUS-01",
        "gymName": "Olympus Fitness",
        "databaseName": "gymverse_tenant_olympus_fitness_100201",
        "tenantAccessToken": "<TENANT_SCOPED_ACCESS_TOKEN>",
        "tenantRefreshToken": "<TENANT_SCOPED_REFRESH_TOKEN>",
        "trialEndDate": "2026-12-02",
        "trialDaysRemaining": 14,
        "registerGym": {
          "tenantId": 101,
          "gymCode": "OLYMPUS-01",
          "gymName": "Olympus Fitness",
          "databaseName": "gymverse_tenant_olympus_fitness_100201",
          "tenantAccessToken": "<TENANT_SCOPED_ACCESS_TOKEN>",
          "tenantRefreshToken": "<TENANT_SCOPED_REFRESH_TOKEN>",
          "trialEndDate": "2026-12-02",
          "trialDaysRemaining": 14,
          "role": "TENANT_ADMIN",
          "adminAuthority": "PRIMARY"
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Missing required fields (gymName, address, city) or duplicate/invalid custom gym code.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `500 Internal Server Error`: Tenant database provisioning or Flyway migration failure (triggers automatic compensation rollback to drop orphan database).
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.user.controller.UserController`
    - **Factory Operation:** `com.company.GymVerse.user.service.RegisterGymService`
    - **Orchestration Service:** `com.company.GymVerse.user.service.TenantProvisioningService`
    - **Validation:** `com.company.GymVerse.user.validations.UserValidations`, `com.company.GymVerse.user.validations.TenantProvisioningValidations`
    - **Mapper:** `com.company.GymVerse.user.mapper.UserMapper`
13. **Business Rules:**
    - **Master-Scoped Lifecycle:** Executed by authenticated master user identity against central catalog before any tenant context is bound.
    - **Zero Passwords in Tenant Database:** Admin operational profile references master identity via `central_user_id`.
    - **Automatic SaaS Trial:** Grants 14 days on default plan ID 1 with 0.00 price paid.
    - **Zero-Lookup Token:** Returned JWT contains `tenantDbName`, enabling zero-central-DB-lookup dynamic routing on subsequent tenant API calls.
    - **Client Neutrality:** The backend provides a single, uniform contract without enforcing client platform headers; client presentation is managed at the UI/frontend level.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/user" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <MASTER_ACCESS_TOKEN>" \
     -d '{
       "userRequestType": "REGISTER_GYM",
       "registerGymRequest": {
         "gymName": "Olympus Fitness",
         "contactEmail": "contact@olympus.com",
         "phoneNumber": "+1555987654",
         "address": "500 Pantheon Way",
         "city": "Athens",
         "logoUrl": "https://cdn.gymverse.com/logos/olympus.png",
         "latitude": 37.9838,
         "longitude": 23.7275,
         "radius": 200.0,
         "openingTime": "06:00:00",
         "closingTime": "22:00:00",
         "timeZone": "Europe/Athens"
       }
     }'
```

<a id="op-3-2"></a>
<a id="fetch-my-tenants"></a>
### 3.2 Fetch My Tenants Directory (`FETCH_MY_TENANTS`)

1. **Operation Name:** Fetch User Tenant Directory
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `/api/user`
4. **Purpose:** Central Master User single-endpoint query operation that returns all gym franchises/centers where the authenticated user holds an association (Admin, Member, Trainer, Staff), complete with operational status, authority level, and active SaaS subscription status.
5. **Authentication & Authorization:** Requires authenticated caller with `MASTER_ACCOUNT` JWT Bearer token.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <MASTER_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "userRequestType": "FETCH_MY_TENANTS",
     "fetchMyTenantsRequest": {
       "role": "TENANT_ADMIN",
       "gymStatus": "ACTIVE"
     }
   }
   ```
   *Note: `fetchMyTenantsRequest` is optional. An empty body `{ "userRequestType": "FETCH_MY_TENANTS" }` returns all associated tenants without filters.*
   **Validation Rules:**
   - `userRequestType`: Required enum string (`FETCH_MY_TENANTS`).
   - `role`: Optional enum string (`TENANT_ADMIN`, `MEMBER`, `TRAINER`, `STAFF`).
   - `gymStatus`: Optional enum string (`ACTIVE`, `SUSPENDED`).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "User tenant directory retrieved successfully",
        "status": 200,
        "fetchMyTenantsResponse": {
          "totalTenants": 1,
          "tenants": [
            {
              "tenantId": 101,
              "gymCode": "OLYMPUS-01",
              "gymName": "Olympus Fitness",
              "logoUrl": "https://cdn.gymverse.com/logos/olympus.png",
              "city": "Athens",
              "address": "500 Pantheon Way",
              "userRole": "TENANT_ADMIN",
              "adminAuthority": "PRIMARY",
              "roleStatus": "ACTIVE",
              "gymStatus": "ACTIVE",
              "subscriptionStatus": "TRIAL",
              "joinedAt": "2026-11-19T06:00:00Z"
            }
          ]
        }
      }
      ```
11. **Error Responses:**
    - `401 Unauthorized`: Missing or invalid Bearer token.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.user.controller.UserController`
    - **Operation Bean:** `com.company.GymVerse.user.service.FetchMyTenantsService`

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/user" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <MASTER_ACCESS_TOKEN>" \
     -d '{
       "userRequestType": "FETCH_MY_TENANTS"
     }'
```

<a id="op-3-3"></a>
<a id="fetch-gym-by-code"></a>
### 3.3 Fetch Gym Details by Code (`FETCH_GYM_BY_CODE`)

1. **Operation Name:** Fetch Gym Details by Code (Discovery Gateway)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `/api/user`
4. **Purpose:** Allows an authenticated central master user to look up and inspect verified gym profile details using a unique discovery `gymCode` (scanned from a QR code or entered manually). Validates that the gym exists, is currently `ACTIVE`, and has an active or trial SaaS subscription before displaying the gym card on the client UI.
5. **Authentication & Authorization:** Requires authenticated caller with `MASTER_ACCOUNT` JWT Bearer token. Tenant tokens (`TENANT_ACCOUNT`) or anonymous requests are rejected with 401 Unauthorized.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <MASTER_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "requestType": "FETCH_GYM_BY_CODE",
     "fetchGymByCodeRequest": {
       "gymCode": "FIT-101"
     }
   }
   ```
   **Validation Rules:**
   - `requestType` (or `userRequestType`): String enum, required (`FETCH_GYM_BY_CODE`).
   - `fetchGymByCodeRequest`: Object, required.
   - `gymCode`: String, required, non-blank, 4 to 10 alphanumeric characters.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Gym details retrieved successfully",
      "status": 200,
      "timestamp": "2026-11-20T15:37:12Z",
      "fetchGymByCodeResponse": {
        "tenantId": 101,
        "gymCode": "FIT-101",
        "gymName": "Iron Paradise Gym",
        "address": "77 Muscle Beach",
        "city": "Venice",
        "phoneNumber": "+1-555-0199",
        "contactEmail": "info@ironparadise.com",
        "logoUrl": "https://cdn.gymverse.com/logos/iron-paradise.png",
        "status": "ACTIVE",
        "subscriptionStatus": "ACTIVE"
      }
    }
    ```
11. **Error Responses:**
    - `400 Bad Request`:
      - Missing or blank `gymCode`.
      - Target gym is `SUSPENDED` or `INACTIVE` (`Gym 'XYZ' is currently SUSPENDED and not accepting new members`).
      - Target gym SaaS subscription is `EXPIRED` or `CANCELLED`.
    - `401 Unauthorized`: Missing, expired, or invalid Master Account Bearer token.
    - `404 Not Found`: No gym exists with the requested `gymCode` (`Gym not found with code: XYZ`).
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.user.controller.UserController`
    - **Operation Bean:** `com.company.GymVerse.user.service.FetchGymByCodeService`
    - **Validations Component:** `com.company.GymVerse.user.validations.UserValidationsImpl`
    - **Helper Component:** `com.company.GymVerse.user.util.UserHelper`
    - **Mapper:** `com.company.GymVerse.user.mapper.UserMapperImpl`

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/user" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <MASTER_ACCESS_TOKEN>" \
     -d '{
       "requestType": "FETCH_GYM_BY_CODE",
       "fetchGymByCodeRequest": {
         "gymCode": "FIT-101"
       }
     }'
```

<a id="op-3-4"></a>
<a id="submit-join-request"></a>
### 3.4 Submit Gym Join Request (`SUBMIT_JOIN_REQUEST`)

1. **Operation Name:** Submit Gym Join Request
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `/api/user`
4. **Purpose:** Allows an authenticated central master user (`MASTER_ACCOUNT` token) to submit a membership application to an active gym tenant. Validates that the caller is not already associated with the gym and does not have an open pending application. Crosses into the isolated tenant database transaction via `TenantRoutingBridge.callInTenantTx`, creates a snapshot of the applicant's central profile, and inserts a new pending request into `join_requests`.
5. **Authentication & Authorization:** Requires authenticated caller with `MASTER_ACCOUNT` JWT Bearer token.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <MASTER_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "requestType": "SUBMIT_JOIN_REQUEST",
     "submitJoinRequest": {
       "gymCode": "FIT-101",
       "requestNotes": "Looking forward to morning weightlifting classes!"
     }
   }
   ```
   **Validation Rules:**
   - `requestType` (or `userRequestType`): String enum, required (`SUBMIT_JOIN_REQUEST`).
   - `submitJoinRequest`: Object, required.
   - `gymCode`: String, required, non-blank, 4 to 10 alphanumeric characters.
   - `requestNotes`: String, optional, max 1000 characters.
10. **Success Response (`201 Created`):**
    ```json
    {
      "message": "Join request submitted successfully. Awaiting gym administrator review.",
      "status": 201,
      "timestamp": "2026-11-20T15:54:22Z",
      "submitJoinRequestResponse": {
        "requestId": 1,
        "gymTenantId": 101,
        "gymCode": "FIT-101",
        "gymName": "Iron Paradise Gym",
        "status": "PENDING",
        "requestNotes": "Looking forward to morning weightlifting classes!",
        "createdAt": "2026-11-20T15:54:22Z"
      }
    }
    ```
11. **Error Responses:**
    - `400 Bad Request`:
      - Missing or blank `gymCode`.
      - `requestNotes` exceeds 1000 characters.
      - User is already an active member or has a pending role assignment in central `user_tenant_roles` (`User is already an active MEMBER in gym tenant 101`).
      - An open pending request already exists in the gym's database (`A pending join request already exists for this user in this gym`).
      - Gym is `SUSPENDED` or `INACTIVE`.
      - Gym SaaS subscription is `EXPIRED` or `CANCELLED`.
    - `401 Unauthorized`: Missing or invalid Master Account Bearer token.
    - `404 Not Found`: No gym exists with the requested `gymCode` (`Gym not found with code: XYZ`).
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.user.controller.UserController`
    - **Operation Bean:** `com.company.GymVerse.user.service.SubmitJoinRequestService`
    - **Validations Component:** `com.company.GymVerse.user.validations.UserValidationsImpl`
    - **Helper Component:** `com.company.GymVerse.user.util.UserHelper`
    - **Mapper:** `com.company.GymVerse.user.mapper.UserMapperImpl`
    - **Routing Bridge:** `com.company.GymVerse.multitanancy.TenantRoutingBridge`

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/user" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <MASTER_ACCESS_TOKEN>" \
     -d '{
       "requestType": "SUBMIT_JOIN_REQUEST",
       "submitJoinRequest": {
         "gymCode": "FIT-101",
         "requestNotes": "Looking forward to morning weightlifting classes!"
       }
     }'
```

---

<a id="section-4"></a>
<a id="tenant-admin-module"></a>
## 4. Tenant Administration Module (`POST /api/tenant-admin`)

<a id="op-4-1"></a>
<a id="fetch-tenant-subscription"></a>
### 4.1 Fetch Tenant SaaS Subscription & Entitlements (`FETCH_TENANT_SUBSCRIPTION`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves real-time SaaS subscription tier status, trial/billing countdown, plan pricing, and feature entitlement limits for the operational gym tenant.
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority. Master tokens (`MASTER_ACCOUNT`) or non-admin roles (`MEMBER`, `TRAINER`, `STAFF`) are strictly rejected with 403 Forbidden.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_TENANT_SUBSCRIPTION",
     "fetchTenantSubscriptionRequest": {
       "includeHistory": false
     }
   }
   ```
   *Note: `fetchTenantSubscriptionRequest` is optional. Tenant identity is resolved securely from caller JWT token claims.*
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_TENANT_SUBSCRIPTION`).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Tenant subscription details retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-19T14:45:00Z",
        "tenantSubscriptionDetailsResponse": {
          "subscriptionId": 901,
          "tenantId": 101,
          "gymCode": "GOLD-01",
          "gymName": "Gold Standard Gym",
          "planId": 1,
          "planName": "Growth Tier",
          "planDescription": "All-inclusive growth plan for expanding clubs",
          "planPrice": 149.99,
          "pricePaid": 0.00,
          "billingCycle": "MONTHLY",
          "status": "TRIAL",
          "startDate": "2026-11-14",
          "endDate": "2026-11-28",
          "daysRemaining": 9,
          "isTrial": true,
          "maxMembers": 500,
          "maxTrainers": 15,
          "analyticsEnabled": true,
          "multiTrainerEnabled": true,
          "customBrandingEnabled": true
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Missing or null `tenantAdminRequestType`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Master account token used instead of tenant-scoped token, or caller lacks `ROLE_TENANT_ADMIN`.
    - `404 Not Found`: No subscription record found for the tenant ID in Central DB.
12. **Implementation Reference:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Operation Bean:** `com.company.GymVerse.tenantAdmin.service.FetchTenantSubscriptionService`
    - **Validator:** `com.company.GymVerse.tenantAdmin.validations.TenantAdminValidations`
    - **Mapper:** `com.company.GymVerse.tenantAdmin.mapper.TenantAdminMapper`

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_TENANT_SUBSCRIPTION"
     }'
```

---

<a id="op-4-2"></a>
<a id="fetch-members-summary"></a>
### 4.2 Fetch Members Summary (`FETCH_MEMBERS_SUMMARY`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Members)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves the Members mini-dashboard counters: total members, currently live checked-in members (delegated to `AttendanceQueryPort`), expired members, and active trial members (supporting both `members.trial_end_date >= today` and active `is_trial = true` memberships/plans).
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_MEMBERS_SUMMARY"
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_MEMBERS_SUMMARY`).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Members summary retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-25T16:10:00Z",
        "membersSummaryResponse": {
          "totalMembersCount": 42,
          "liveCount": 0,
          "expiredCount": 5,
          "trialCount": 7
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Missing or null `tenantAdminRequestType`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Master account token used instead of tenant-scoped token, or caller lacks `ROLE_TENANT_ADMIN`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.members.FetchMembersSummaryService`
    - **Specification:** `com.company.GymVerse.tenantAdmin.specifications.members.MemberSpecification`
    - **Mapper:** `com.company.GymVerse.tenantAdmin.mapper.TenantAdminMapperImpl`
13. **Business Rules:**
    - `liveCount` delegates to `AttendanceQueryPort.getLiveAttendanceSummary(...)` (currently stubbed to `0` until the Attendance module arrives).
    - `trialCount` classifies both date-based trials (`members.trial_end_date >= today`) and flag-based trials (`is_trial = true` on active `member_memberships` or `membership_plans` with `end_date >= today`).

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_MEMBERS_SUMMARY"
     }'
```

---

<a id="op-4-3"></a>
<a id="fetch-members"></a>
### 4.3 Fetch Members Directory (`FETCH_MEMBERS`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Members)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves a paginated, sorted, and dynamically filtered directory of gym members (`ALL`, `LIVE`, `EXPIRED`, `TRIAL`) with partial case-insensitive search across name, email, phone number, and `gymId`.
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_MEMBERS",
     "fetchMembersRequest": {
       "statusFilter": "ALL",
       "search": "rivera",
       "page": 0,
       "size": 10,
       "sortBy": "user.firstName",
       "sortDirection": "asc"
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_MEMBERS`).
   - `fetchMembersRequest`: Optional; defaults to `statusFilter = ALL`, `page = 0`, `size = 10`, `sortBy = "id"`, `sortDirection = "asc"`.
   - `statusFilter`: Optional enum (`ALL`, `LIVE`, `EXPIRED`, `TRIAL`).
   - `page`: Integer `>= 0`.
   - `size`: Integer `1..100`.
   - `sortBy`: Whitelisted fields only (`id`, `joinDate`, `gymId`, `user.firstName`).
   - `sortDirection`: `asc` or `desc`.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Members retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-25T16:10:00Z",
        "membersPageResponse": {
          "content": [
            {
              "memberId": 1,
              "gymId": "MEM-A1B2C3D4",
              "fullName": "Alex Rivera",
              "email": "alex@gym.com",
              "phoneNumber": "555-0101",
              "planName": "Elite Monthly",
              "tier": "ELITE",
              "themeKey": "GOLDEN",
              "membershipStatus": "ACTIVE",
              "daysRemaining": 20,
              "paidAmount": 60.00,
              "finalPrice": 100.00,
              "paymentStatus": "PARTIALLY_PAID",
              "checkedInToday": false
            }
          ],
          "page": 0,
          "size": 10,
          "totalElements": 1,
          "totalPages": 1,
          "last": true
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Invalid `page`, `size`, `sortBy`, `sortDirection`, or `statusFilter`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Caller lacks `TENANT_ACCOUNT` or `ROLE_TENANT_ADMIN`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.members.FetchMembersService`
    - **Specification:** `com.company.GymVerse.tenantAdmin.specifications.members.MemberSpecification`
    - **Request DTO:** `com.company.GymVerse.tenantAdmin.request.members.FetchMembersRequest`
    - **Response DTO:** `com.company.GymVerse.tenantAdmin.response.members.MemberListItemResponse`
13. **Business Rules:**
    - `LIVE` delegates live member ID lookup to `AttendanceQueryPort.getLiveMemberIds()` (returns an empty page safely while stubbed).
    - `checkedInToday` delegates to `AttendanceQueryPort.getMemberAttendanceSnapshot(memberId)`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_MEMBERS",
       "fetchMembersRequest": {
         "statusFilter": "ALL",
         "page": 0,
         "size": 10,
         "sortBy": "joinDate",
         "sortDirection": "desc"
       }
     }'
```

---

<a id="op-4-4"></a>
<a id="fetch-member-details"></a>
### 4.4 Fetch Member Details (`FETCH_MEMBER_DETAILS`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Members)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves the full Member Details view structured across 4 UI cards: Attendance & Activity, Quick Stats, Membership Details, and Contact Details.
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_MEMBER_DETAILS",
     "fetchMemberDetailsRequest": {
       "memberId": 1
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_MEMBER_DETAILS`).
   - `fetchMemberDetailsRequest`: Required object.
   - `memberId`: Required positive `Long` (`> 0`).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Member details retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-25T16:10:00Z",
        "memberDetailsResponse": {
          "attendanceActivity": {
            "totalVisitCount": 0,
            "currentStreak": 0,
            "dailyAttendance": {
              "checkedIn": false,
              "checkInTime": null,
              "elapsedMinutes": null
            }
          },
          "quickStats": {
            "totalAmountPaid": 140.00,
            "daysLeftUntilExpiry": 20
          },
          "membershipDetails": {
            "planName": "Elite Monthly",
            "tier": "ELITE",
            "themeKey": "GOLDEN",
            "facilities": ["Cardio", "Weightlifting"],
            "joinDate": "2026-11-15",
            "startDate": "2026-11-15",
            "expiryDate": "2026-12-15",
            "remainingDays": 20,
            "finalPrice": 100.00,
            "paidAmount": 60.00,
            "paymentStatus": "PARTIALLY_PAID",
            "isTrial": false,
            "membershipStatus": "ACTIVE"
          },
          "contactDetails": {
            "memberId": 1,
            "gymId": "MEM-A1B2C3D4",
            "firstName": "Alex",
            "lastName": "Rivera",
            "email": "alex@gym.com",
            "phoneNumber": "555-0101"
          }
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Missing payload or non-positive `memberId`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Caller lacks `TENANT_ACCOUNT` or `ROLE_TENANT_ADMIN`.
    - `404 Not Found`: No member exists with the specified `memberId`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.members.FetchMemberDetailsService`
    - **Request DTO:** `com.company.GymVerse.tenantAdmin.request.members.FetchMemberDetailsRequest`
    - **Response DTO:** `com.company.GymVerse.tenantAdmin.response.members.MemberDetailsResponse`
13. **Business Rules:**
    - `attendanceActivity` delegates to `AttendanceQueryPort.getMemberAttendanceSnapshot(memberId)`.
    - `quickStats.totalAmountPaid` sums all `revenue.amount` entries tied to the member's memberships.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_MEMBER_DETAILS",
       "fetchMemberDetailsRequest": {
         "memberId": 1
       }
     }'
```

---

<a id="op-4-5"></a>
<a id="fetch-trainers-summary"></a>
### 4.5 Fetch Trainers Summary (`FETCH_TRAINERS_SUMMARY`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Trainers / Staff)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves the Trainers mini-dashboard summary: total trainers, active trainers, active live trainers count, and average trainer attendance rate (live/attendance metrics delegated to `AttendanceQueryPort`).
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_TRAINERS_SUMMARY"
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_TRAINERS_SUMMARY`).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Trainers summary retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-25T16:28:00Z",
        "trainersSummaryResponse": {
          "totalTrainersCount": 8,
          "activeTrainersCount": 7,
          "activeLiveCount": 0,
          "avgAttendanceRate": 0.0
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Missing or null `tenantAdminRequestType`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Master account token used instead of tenant-scoped token, or caller lacks `ROLE_TENANT_ADMIN`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.trainers.FetchTrainersSummaryService`
    - **Response DTO:** `com.company.GymVerse.tenantAdmin.response.trainers.TrainersSummaryResponse`
13. **Business Rules:**
    - `activeLiveCount` and `avgAttendanceRate` delegate to `AttendanceQueryPort.getTrainerAttendanceSummary()` (stubbed to `0` / `0.0` until the Attendance module arrives).

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_TRAINERS_SUMMARY"
     }'
```

---

<a id="op-4-6"></a>
<a id="fetch-trainers"></a>
### 4.6 Fetch Trainers Address Book (`FETCH_TRAINERS`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Trainers / Staff)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves a paginated, sorted, and JPA Specification-filtered address book of gym trainers, including assigned member counts.
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_TRAINERS",
     "fetchTrainersRequest": {
       "active": true,
       "specialization": "Strength",
       "search": "marcus",
       "page": 0,
       "size": 10,
       "sortBy": "user.firstName",
       "sortDirection": "asc"
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_TRAINERS`).
   - `fetchTrainersRequest`: Optional; defaults to `page = 0`, `size = 10`, `sortBy = "id"`, `sortDirection = "asc"`.
   - `active`: Optional boolean filter.
   - `specialization`: Optional partial case-insensitive match.
   - `search`: Optional partial case-insensitive match across `firstName`, `lastName`, `email`, `phoneNumber`, and `specialization`.
   - `sortBy`: Whitelisted fields only (`id`, `joinedDate`, `specialization`, `user.firstName`).
   - `sortDirection`: `asc` or `desc`.
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Trainers retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-25T16:28:00Z",
        "trainersPageResponse": {
          "content": [
            {
              "trainerId": 1,
              "userId": 201,
              "firstName": "Marcus",
              "lastName": "Vance",
              "email": "marcus@gym.com",
              "phoneNumber": "555-8001",
              "specialization": "Strength & Conditioning",
              "experienceYears": 8,
              "bio": "Certified CSCS powerlifting coach",
              "joinedDate": "2026-05-25",
              "active": true,
              "assignedMembersCount": 12
            }
          ],
          "page": 0,
          "size": 10,
          "totalElements": 1,
          "totalPages": 1,
          "last": true
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Invalid `page`, `size`, `sortBy`, or `sortDirection`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Caller lacks `TENANT_ACCOUNT` or `ROLE_TENANT_ADMIN`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.trainers.FetchTrainersService`
    - **Specification:** `com.company.GymVerse.tenantAdmin.specifications.trainers.TrainerSpecification`
    - **Request DTO:** `com.company.GymVerse.tenantAdmin.request.trainers.FetchTrainersRequest`
    - **Response DTO:** `com.company.GymVerse.tenantAdmin.response.trainers.TrainerItemResponse`
13. **Business Rules:**
    - `assignedMembersCount` is computed via a single grouped query across `members.trainer_id` for all trainers on the current page.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_TRAINERS",
       "fetchTrainersRequest": {
         "active": true,
         "page": 0,
         "size": 10,
         "sortBy": "user.firstName",
         "sortDirection": "asc"
       }
     }'
```

---

<a id="op-4-7"></a>
<a id="fetch-finance-overview"></a>
### 4.7 Fetch Finance Overview (`FETCH_FINANCE_OVERVIEW`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Finance)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves `WEEKLY`, `MONTHLY`, or `YEARLY` financial analytics including total revenue, total expense, net profit, budget-used percentage, expense category breakdown, cash vs online collections, and revenue source breakdown (`NEW_MEMBERSHIP`, `RENEWAL`, `OTHER`).
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_FINANCE_OVERVIEW",
     "fetchFinanceOverviewRequest": {
       "periodType": "MONTHLY",
       "referenceDate": "2026-11-25"
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_FINANCE_OVERVIEW`).
   - `fetchFinanceOverviewRequest`: Optional; defaults to `periodType = MONTHLY` and `referenceDate = today (UTC)`.
   - `periodType`: Optional enum (`WEEKLY`, `MONTHLY`, `YEARLY`).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Finance overview retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-25T16:35:00Z",
        "financeOverviewResponse": {
          "periodType": "MONTHLY",
          "startDate": "2026-11-01",
          "endDate": "2026-11-30",
          "totalRevenue": 1000.00,
          "totalExpense": 400.00,
          "netProfit": 600.00,
          "budgetUsedPercentage": 40.00,
          "expenseBreakdown": [
            {
              "category": "RENT",
              "amount": 300.00,
              "percentageOfExpense": 75.00
            },
            {
              "category": "ELECTRICITY",
              "amount": 100.00,
              "percentageOfExpense": 25.00
            }
          ],
          "collectionBreakdown": {
            "cashCollected": 400.00,
            "onlineCollected": 600.00,
            "totalCollected": 1000.00
          },
          "revenueBreakdown": {
            "newMembershipRevenue": 0.00,
            "renewalRevenue": 600.00,
            "otherRevenue": 400.00,
            "totalRevenue": 1000.00
          }
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Missing/invalid `tenantAdminRequestType` or invalid `periodType`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Caller lacks `TENANT_ACCOUNT` or `ROLE_TENANT_ADMIN`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.finance.FetchFinanceOverviewService`
    - **Helper:** `com.company.GymVerse.tenantAdmin.helper.FinancePeriodHelper`
    - **Response DTO:** `com.company.GymVerse.tenantAdmin.response.finance.FinanceOverviewResponse`
13. **Business Rules:**
    - All monetary amounts and percentages use `BigDecimal` (`RoundingMode.HALF_UP`, scale 2).
    - `budgetUsedPercentage` safely returns `0.00` when `totalRevenue == 0`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_FINANCE_OVERVIEW",
       "fetchFinanceOverviewRequest": {
         "periodType": "MONTHLY"
       }
     }'
```

---

<a id="op-4-8"></a>
<a id="fetch-expense-transactions"></a>
### 4.8 Fetch Expense Transactions (`FETCH_EXPENSE_TRANSACTIONS`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Finance)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves a paginated, sorted, and JPA Specification-filtered ledger of gym operational expenses.
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_EXPENSE_TRANSACTIONS",
     "fetchExpenseTransactionsRequest": {
       "periodType": "MONTHLY",
       "category": "ALL",
       "search": "electric",
       "page": 0,
       "size": 10,
       "sortBy": "expenseDate",
       "sortDirection": "desc"
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_EXPENSE_TRANSACTIONS`).
   - `startDate` / `endDate`: Optional inclusive `LocalDate` bounds (`startDate <= endDate`). When omitted and `periodType` is provided, `FinancePeriodHelper` resolves the date window.
   - `category`: Optional (`ALL` or `ExpenseCategory`: `ELECTRICITY`, `STAFF_SALARY`, `RENT`, `MACHINE_REPAIR`, `WATER_BILL`, `MAINTENANCE`, `OTHER`).
   - `sortBy`: Whitelisted fields only (`id`, `expenseDate`, `amount`, `category`, `title`).
   - `sortDirection`: `asc` or `desc` (defaults to `desc` on `expenseDate`).
10. **Success Response:**
    - **HTTP Status:** `200 OK`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Expense transactions retrieved successfully",
        "status": 200,
        "timestamp": "2026-11-25T16:35:00Z",
        "expenseTransactionsPageResponse": {
          "content": [
            {
              "id": 2,
              "title": "Electric Meter",
              "description": "Peak AC usage",
              "amount": 100.00,
              "category": "ELECTRICITY",
              "expenseDate": "2026-11-24",
              "recordedByAdminId": 1,
              "recordedByAdminName": "Admin Owner"
            }
          ],
          "page": 0,
          "size": 10,
          "totalElements": 1,
          "totalPages": 1,
          "last": true
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Invalid `category`, `startDate > endDate`, `page`, `size`, `sortBy`, or `sortDirection`.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Caller lacks `TENANT_ACCOUNT` or `ROLE_TENANT_ADMIN`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.finance.FetchExpenseTransactionsService`
    - **Specification:** `com.company.GymVerse.tenantAdmin.specifications.finance.ExpenseSpecification`
13. **Business Rules:**
    - Explicit `startDate`/`endDate` takes precedence over `periodType`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_EXPENSE_TRANSACTIONS",
       "fetchExpenseTransactionsRequest": {
         "periodType": "MONTHLY",
         "page": 0,
         "size": 10,
         "sortBy": "expenseDate",
         "sortDirection": "desc"
       }
     }'
```

---

<a id="op-4-9"></a>
<a id="create-expense"></a>
### 4.9 Create Expense (`CREATE_EXPENSE`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Finance)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Records a new operational gym expense linked to the authenticated tenant administrator and returns `201 Created`.
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "CREATE_EXPENSE",
     "createExpenseRequest": {
       "title": "Cleaning Supplies",
       "category": "OTHER",
       "customCategory": "Sanitation",
       "amount": 45.00,
       "description": "Disinfectant wipes and sanitizer",
       "expenseDate": "2026-11-25"
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`CREATE_EXPENSE`).
   - `createExpenseRequest`: Required object.
   - `title`: Required, non-blank, max 200 characters.
   - `category`: Required, non-blank; maps standard `ExpenseCategory` values (`ELECTRICITY`, `STAFF_SALARY`, `RENT`, `MACHINE_REPAIR`, `WATER_BILL`, `MAINTENANCE`, `OTHER`) or falls back to `OTHER` for custom free-text labels.
   - `customCategory`: Optional, max 100 characters.
   - `amount`: Required, `BigDecimal > 0`, max 2 decimal places.
   - `description`: Optional, max 2000 characters.
   - `expenseDate`: Optional `LocalDate` (defaults to today).
10. **Success Response:**
    - **HTTP Status:** `201 Created`
    - **Response Body (`application/json`):**
      ```json
      {
        "message": "Expense recorded successfully",
        "status": 201,
        "timestamp": "2026-11-25T16:35:00Z",
        "expenseTransactionResponse": {
          "id": 3,
          "title": "Cleaning Supplies",
          "description": "[Sanitation] Disinfectant wipes and sanitizer",
          "amount": 45.00,
          "category": "OTHER",
          "expenseDate": "2026-11-25",
          "recordedByAdminId": 1,
          "recordedByAdminName": "Admin Owner"
        }
      }
      ```
11. **Error Responses:**
    - `400 Bad Request`: Blank `title` or `category`, `amount <= 0`, or field length violations.
    - `401 Unauthorized`: Missing or invalid Bearer token.
    - `403 Forbidden`: Caller lacks `TENANT_ACCOUNT` or `ROLE_TENANT_ADMIN`.
12. **Implementation References:**
    - **Controller:** `com.company.GymVerse.tenantAdmin.controller.TenantAdminController`
    - **Factory:** `com.company.GymVerse.tenantAdmin.factory.TenantAdminFactory`
    - **Service:** `com.company.GymVerse.tenantAdmin.service.finance.CreateExpenseService`
    - **Validator:** `com.company.GymVerse.tenantAdmin.validations.TenantAdminValidationsImpl`
    - **Mapper:** `com.company.GymVerse.tenantAdmin.mapper.TenantAdminMapperImpl`
13. **Business Rules:**
    - Custom category labels supplied via `customCategory` (or custom `category` text) are preserved cleanly in `description` alongside `ExpenseCategory.OTHER`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "CREATE_EXPENSE",
       "createExpenseRequest": {
         "title": "Monthly Rent",
         "category": "RENT",
         "amount": 1200.00,
         "description": "Gym facility lease"
       }
     }'
```

---

<a id="op-4-10"></a>
<a id="fetch-plans-summary"></a>
### 4.10 Fetch Plans Summary (`FETCH_PLANS_SUMMARY`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Plans)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves the Plans mini-dashboard metrics: total active plans, total plans, and per-tier breakdown with theme keys.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_PLANS_SUMMARY"
   }
   ```
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Plans summary retrieved successfully",
      "status": 200,
      "timestamp": "2026-11-25T16:40:00Z",
      "plansSummaryResponse": {
        "totalActivePlans": 4,
        "totalPlans": 5,
        "tierBreakdown": [
          { "tierName": "ELITE", "themeKey": "GOLDEN", "totalPlanCount": 3, "activePlanCount": 2 },
          { "tierName": "LEGENDARY", "themeKey": "PURPLE", "totalPlanCount": 2, "activePlanCount": 2 }
        ]
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `TenantAdminController`, `TenantAdminFactory`, `FetchPlansSummaryService`, `PlansSummaryResponse`.
13. **Business Rules:** Default tiers (`ELITE` -> `GOLDEN`, `LEGENDARY` -> `PURPLE`) appear before custom tiers ordered alphabetically.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{ "tenantAdminRequestType": "FETCH_PLANS_SUMMARY" }'
```

---

<a id="op-4-11"></a>
<a id="fetch-plan-filter-options"></a>
### 4.11 Fetch Plan Filter Options (`FETCH_PLAN_FILTER_OPTIONS`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Plans)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Returns persisted plan tiers, saved gym facilities, and the 20 canonical custom themes for Plans filters and Create Plan dropdowns.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_PLAN_FILTER_OPTIONS"
   }
   ```
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Plan filter options retrieved successfully",
      "status": 200,
      "timestamp": "2026-11-25T16:40:00Z",
      "planFilterOptionsResponse": {
        "tiers": [
          { "id": 1, "name": "ELITE", "themeKey": "GOLDEN", "defaultTier": true }
        ],
        "facilities": ["Cardio", "Sauna", "Weightlifting"],
        "customThemes": ["OCEAN_BLUE", "EMERALD_GREEN", "CRIMSON_RED"]
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `TenantAdminController`, `FetchPlanFilterOptionsService`, `PlanFilterOptionsResponse`.
13. **Business Rules:** `customThemes` excludes `GOLDEN` and `PURPLE` (reserved for `ELITE` and `LEGENDARY`).

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{ "tenantAdminRequestType": "FETCH_PLAN_FILTER_OPTIONS" }'
```

---

<a id="op-4-12"></a>
<a id="fetch-plans"></a>
### 4.12 Fetch Plans Catalog (`FETCH_PLANS`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Plans)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves a paginated, sorted, and JPA Specification-filtered list of gym membership plans.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_PLANS",
     "fetchPlansRequest": {
       "tier": "ELITE",
       "hasOffer": true,
       "active": true,
       "isTrial": false,
       "search": "summer",
       "page": 0,
       "size": 10,
       "sortBy": "tier",
       "sortDirection": "asc"
     }
   }
   ```
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Membership plans retrieved successfully",
      "status": 200,
      "timestamp": "2026-11-25T16:40:00Z",
      "plansPageResponse": {
        "content": [
          {
            "id": 1,
            "name": "Elite Summer Offer",
            "description": "Full gym & sauna access",
            "tierId": 1,
            "tierName": "ELITE",
            "themeKey": "GOLDEN",
            "facilities": ["Cardio", "Weightlifting"],
            "basePrice": 100.00,
            "discountType": "PERCENTAGE",
            "discountValue": 15.00,
            "finalPrice": 85.00,
            "hasOffer": true,
            "durationDays": 30,
            "isTrial": false,
            "active": true
          }
        ],
        "page": 0,
        "size": 10,
        "totalElements": 1,
        "totalPages": 1,
        "last": true
      }
    }
    ```
11. **Error Responses:** `400 Bad Request` (invalid pagination/sortBy), `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `FetchPlansService`, `MembershipPlanSpecification`, `FetchPlansRequest`, `PlanItemResponse`.
13. **Business Rules:** Whitelisted sort fields: `id`, `name`, `basePrice`, `finalPrice`, `durationDays`, `active`, `tier` (mapped to `planTier.name`).

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_PLANS",
       "fetchPlansRequest": { "tier": "ALL", "page": 0, "size": 10 }
     }'
```

---

<a id="op-4-13"></a>
<a id="create-plan"></a>
### 4.13 Create Membership Plan (`CREATE_PLAN`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Plans)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Creates a membership plan with default or custom tier + theme, reusable facilities, and optional discount pricing, returning `201 Created`.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "CREATE_PLAN",
     "createPlanRequest": {
       "name": "Spartan Trial Pass",
       "description": "7-day introductory pass",
       "tier": "SPARTAN",
       "customTheme": "EMERALD_GREEN",
       "facilities": ["Cardio", "CrossFit"],
       "basePrice": 0.00,
       "durationDays": 7,
       "isTrial": true
     }
   }
   ```
10. **Success Response (`201 Created`):**
    ```json
    {
      "message": "Membership plan created successfully",
      "status": 201,
      "timestamp": "2026-11-25T16:40:00Z",
      "planItemResponse": {
        "id": 2,
        "name": "Spartan Trial Pass",
        "description": "7-day introductory pass",
        "tierId": 3,
        "tierName": "SPARTAN",
        "themeKey": "EMERALD_GREEN",
        "facilities": ["Cardio", "CrossFit"],
        "basePrice": 0.00,
        "finalPrice": 0.00,
        "hasOffer": false,
        "durationDays": 7,
        "isTrial": true,
        "active": true
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `409 Conflict` (duplicate plan name or active trial plan already exists).
12. **Implementation References:** `CreatePlanService`, `PlanHelper`, `MembershipCalculationHelper`, `CreatePlanRequest`.
13. **Business Rules:** Auto-persists new custom tiers and facility names for reuse in filter dropdowns. Trial plans (`isTrial = true`) must have `basePrice = 0.00`, cannot carry discounts, and at most one active trial plan may exist per gym.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "CREATE_PLAN",
       "createPlanRequest": {
         "name": "Elite Monthly",
         "tier": "ELITE",
         "facilities": ["Weightlifting", "Cardio"],
         "basePrice": 100.00,
         "durationDays": 30
       }
     }'
```

---

<a id="op-4-14"></a>
<a id="update-plan-availability"></a>
### 4.14 Update Plan Availability (`UPDATE_PLAN_AVAILABILITY`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Plans)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Toggles a membership plan's `active` status.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "UPDATE_PLAN_AVAILABILITY",
     "updatePlanAvailabilityRequest": {
       "planId": 1,
       "active": false
     }
   }
   ```
10. **Success Response (`200 OK`):** Returns updated `planItemResponse`.
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`, `409 Conflict` (reactivating a trial plan while another active trial exists).
12. **Implementation References:** `UpdatePlanAvailabilityService`, `UpdatePlanAvailabilityRequest`.
13. **Business Rules:** Inactive plans cannot be assigned when approving new join requests. At most one active trial plan may exist per gym.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "UPDATE_PLAN_AVAILABILITY",
       "updatePlanAvailabilityRequest": { "planId": 1, "active": false }
     }'
```

---

<a id="op-4-15"></a>
<a id="fetch-join-requests"></a>
### 4.15 Fetch Join Requests (`FETCH_JOIN_REQUESTS`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Join Requests)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves a paginated, sorted, and filtered list of prospective member join requests.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_JOIN_REQUESTS",
     "fetchJoinRequestsRequest": {
       "status": "PENDING",
       "search": "rivera",
       "page": 0,
       "size": 10,
       "sortBy": "createdAt",
       "sortDirection": "desc"
     }
   }
   ```
10. **Success Response (`200 OK`):** Returns `joinRequestsPageResponse` (`PagedResponse<JoinRequestItemResponse>`).
11. **Error Responses:** `400 Bad Request` (invalid status filter or sortBy), `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `FetchJoinRequestsService`, `JoinRequestSpecification`, `FetchJoinRequestsRequest`.
13. **Business Rules:** `status` supports `ALL`, `PENDING`, `APPROVED`, `REJECTED`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_JOIN_REQUESTS",
       "fetchJoinRequestsRequest": { "status": "PENDING", "page": 0, "size": 10 }
     }'
```

---

<a id="op-4-16"></a>
<a id="approve-join-request"></a>
### 4.16 Approve Join Request (`APPROVE_JOIN_REQUEST`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Join Requests)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Approves a `PENDING` join request, records `PAID` or `PARTIALLY_PAID` payment, provisions `TenantUser`, `Member` (`MEM-XXXXXXXX`), `MemberMembership`, `Revenue`, and Central `UserTenantRole` (`MEMBER`, `ACTIVE`).
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "APPROVE_JOIN_REQUEST",
     "approveJoinRequest": {
       "joinRequestId": 1,
       "planId": 1,
       "paymentStatus": "PARTIALLY_PAID",
       "paidAmount": 40.00,
       "paymentMode": "CASH",
       "transactionReference": "CASH-001",
       "adminNotes": "Remaining balance due next week",
       "independent": true
     }
   }
   ```
10. **Success Response (`200 OK`):** Returns `approveJoinRequestResponse` (`joinRequestId`, `memberId`, `membershipId`, `gymId`, `status`, `paymentStatus`, `paymentMode`, `paidAmount`, `finalPrice`, `remainingDue`, `startDate`, `endDate`).
11. **Error Responses:** `400 Bad Request` (invalid payment invariant), `403 Forbidden` (SaaS `maxMembers` quota exceeded), `404 Not Found`, `409 Conflict`.
12. **Implementation References:** `ApproveJoinRequestService`, `JoinRequestHelper`, `ApproveJoinRequest`, `ApproveJoinRequestResponse`.
13. **Business Rules:** Executes Tenant and Central transactions cleanly with tenant compensation rollback if Central `UserTenantRole` write fails.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "APPROVE_JOIN_REQUEST",
       "approveJoinRequest": {
         "joinRequestId": 1,
         "planId": 1,
         "paymentStatus": "PAID",
         "paidAmount": 100.00,
         "paymentMode": "ONLINE"
       }
     }'
```

---

<a id="op-4-17"></a>
<a id="reject-join-request"></a>
### 4.17 Reject Join Request (`REJECT_JOIN_REQUEST`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Join Requests)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Marks a `PENDING` join request as `REJECTED` with optional `adminNotes`.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` token with `ROLE_TENANT_ADMIN`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "REJECT_JOIN_REQUEST",
     "rejectJoinRequest": {
       "joinRequestId": 1,
       "adminNotes": "Evening capacity currently full"
     }
   }
   ```
10. **Success Response (`200 OK`):** Returns updated `joinRequestItemResponse`.
11. **Error Responses:** `400 Bad Request` (request is not `PENDING`), `404 Not Found`.
12. **Implementation References:** `RejectJoinRequestService`, `RejectJoinRequest`.
13. **Business Rules:** Re-reviewing an already `APPROVED` or `REJECTED` request is strictly rejected.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "REJECT_JOIN_REQUEST",
       "rejectJoinRequest": { "joinRequestId": 1, "adminNotes": "Incomplete documents" }
     }'
```

---

<a id="op-4-18"></a>
<a id="fetch-admin-dashboard"></a>
### 4.18 Fetch Admin Dashboard (`FETCH_ADMIN_DASHBOARD`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Dashboard)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Retrieves the executive Admin Dashboard snapshot: KPIs (`totalMembers`, `liveMembers`, `totalRevenue`, `activeRate`), active tier breakdowns, membership card, revenue card (`NEW_MEMBERSHIP`, `RENEWAL`, `OTHER`), and expiring-soon card (`expiringSoonWindowDays`, `expiringSoonCount`, `liveExpiringSoonCount`).
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_ADMIN_DASHBOARD",
     "fetchAdminDashboardRequest": {
       "referenceDate": "2026-11-25"
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_ADMIN_DASHBOARD`).
   - `fetchAdminDashboardRequest`: Optional (`referenceDate` defaults to today).
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Admin dashboard retrieved successfully",
      "status": 200,
      "timestamp": "2026-11-25T16:40:00Z",
      "adminDashboardResponse": {
        "totalMembers": 10,
        "liveMembers": 0,
        "totalRevenue": 950.00,
        "activeRate": 80.00,
        "activeByTier": [
          { "tierName": "ELITE", "themeKey": "GOLDEN", "count": 5 },
          { "tierName": "LEGENDARY", "themeKey": "PURPLE", "count": 3 }
        ],
        "membershipCard": {
          "totalMembers": 10,
          "tierBreakdown": [
            { "tierName": "ELITE", "themeKey": "GOLDEN", "count": 5 },
            { "tierName": "LEGENDARY", "themeKey": "PURPLE", "count": 3 }
          ]
        },
        "revenueCard": {
          "totalRevenue": 950.00,
          "newMembershipRevenue": 500.00,
          "renewalRevenue": 300.00,
          "otherRevenue": 150.00
        },
        "membershipExpiryCard": {
          "expiringSoonCount": 3,
          "expiringSoonWindowDays": 7,
          "liveExpiringSoonCount": 0
        }
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `TenantAdminController`, `FetchAdminDashboardService`, `AdminDashboardResponse`.
13. **Business Rules:** `liveMembers` and `liveExpiringSoonCount` delegate to `AttendanceQueryPort` (stubbed to `0`). `activeRate` returns `0.00` safely when `totalMembers == 0`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_ADMIN_DASHBOARD"
     }'
```

---

<a id="op-4-19"></a>
<a id="fetch-live-roster"></a>
### 4.19 Fetch Live Roster (`FETCH_LIVE_ROSTER`)

1. **Feature / Module:** Tenant Administration (`tenantAdmin` — Live Roster)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/tenant-admin`
4. **Purpose:** Queries live occupancy metrics (`totalLiveCount`, `avgTimeSpentMinutes`, `liveExpiredCount`, `liveTrialCount`) and a paginated list of members currently checked into the gym via `AttendanceQueryPort`.
5. **Authentication & Authorization:** Requires authenticated caller with `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN` authority.
6. **Request Headers:**
   - `Content-Type: application/json`
   - `Accept: application/json`
   - `Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "tenantAdminRequestType": "FETCH_LIVE_ROSTER",
     "fetchLiveRosterRequest": {
       "search": "alex",
       "membershipFilter": "ALL",
       "page": 0,
       "size": 10,
       "sortBy": "checkInTime",
       "sortDirection": "desc"
     }
   }
   ```
   **Validation Rules:**
   - `tenantAdminRequestType`: Required enum string (`FETCH_LIVE_ROSTER`).
   - `membershipFilter`: Optional (`ALL`, `EXPIRED`, `TRIAL`, defaults to `ALL`).
   - `sortBy`: Whitelisted fields only (`checkInTime`, `memberName`, `elapsedMinutes`).
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Live roster retrieved successfully",
      "status": 200,
      "timestamp": "2026-11-25T16:40:00Z",
      "liveRosterResponse": {
        "totalLiveCount": 0,
        "avgTimeSpentMinutes": 0.0,
        "liveExpiredCount": 0,
        "liveTrialCount": 0,
        "roster": {
          "content": [],
          "page": 0,
          "size": 10,
          "totalElements": 0,
          "totalPages": 0,
          "last": true
        }
      }
    }
    ```
11. **Error Responses:** `400 Bad Request` (invalid `membershipFilter`, pagination, or `sortBy`), `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `TenantAdminController`, `FetchLiveRosterService`, `AttendanceQueryPort`, `LiveRosterResponse`.
13. **Business Rules:** Delegates all live traffic queries to `AttendanceQueryPort` until the Attendance module arrives.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/tenant-admin" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_SCOPED_ACCESS_TOKEN>" \
     -d '{
       "tenantAdminRequestType": "FETCH_LIVE_ROSTER",
       "fetchLiveRosterRequest": {
         "membershipFilter": "ALL",
         "page": 0,
         "size": 10
       }
     }'
```


> **Note:** The Tenant Administration module handles In-Gym Operational management (Tier 2 Tenant-Scoped) requiring an authenticated caller with a `TENANT_ACCOUNT` token and `ROLE_TENANT_ADMIN`. Operational endpoints (e.g. Story 4.6 subscription insights and plan upgrades) are documented here.

---

<a id="section-5"></a>
<a id="member-module"></a>
## 5. Tenant Member Gateway (`POST /api/member`)

All Tenant Member endpoints share the single unified endpoint `POST http://localhost:8080/api/member`, guarded at the Spring Security filter layer for `TENANT_ACCOUNT` tokens with `ROLE_MEMBER`. Both `memberRequestType` and legacy `requestType` discriminator keys are accepted.

<a id="op-5-1"></a>
### 5.1 Check In (`CHECK_IN`)

1. **Feature / Module:** Tenant Member (`member/service/attendance` -> `attendance`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Checks a member into the gym after verifying Haversine coordinates fall inside `gym_config` radius and no active `PRESENT` session exists, and updates same-day friend streaks.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "CHECK_IN",
     "checkInRequest": {
       "latitude": 19.0760,
       "longitude": 72.8777
     }
   }
   ```
   **Validation Rules:** `latitude` and `longitude` required (`Double`, finite); caller must be inside gym geofence radius; no open `PRESENT` session allowed.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Checked in successfully",
      "status": 200,
      "timestamp": "2026-11-30T05:30:00Z",
      "checkInResponse": {
        "checkInTime": "2026-11-30T05:30:00Z"
      }
    }
    ```
11. **Error Responses:** `400 Bad Request` (null coordinates / outside gym radius), `401 Unauthorized`, `403 Forbidden`, `404 Not Found` (missing `GymConfig` or member profile), `409 Conflict` (already checked in).
12. **Implementation References:** `MemberController`, `MemberCheckInService`, `AttendanceTrackingServiceImpl`, `FriendStreakService`.
13. **Business Rules:** Delegates geofencing and session creation to reusable `/attendance`; updates `FriendStreak` if any friend also attended today.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"CHECK_IN","checkInRequest":{"latitude":19.0760,"longitude":72.8777}}'
```

---

<a id="op-5-2"></a>
### 5.2 Check Out (`CHECK_OUT`)

1. **Feature / Module:** Tenant Member (`member/service/attendance` -> `attendance`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Manually checks the member out while inside the gym geofence radius (`AttendanceStatus.CHECKED_OUT`) and updates joint friend check-out counters.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "CHECK_OUT",
     "checkOutRequest": {
       "latitude": 19.0760,
       "longitude": 72.8777
     }
   }
   ```
   **Validation Rules:** `latitude` and `longitude` required inside gym radius; active `PRESENT` session required.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Checked out successfully",
      "status": 200,
      "timestamp": "2026-11-30T06:45:00Z",
      "checkOutResponse": {
        "checkOutTime": "2026-11-30T06:45:00Z",
        "autoCheckedOut": false
      }
    }
    ```
11. **Error Responses:** `400 Bad Request` (outside radius / no active session), `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `MemberCheckOutService`, `AttendanceTrackingServiceImpl`, `FriendStreakService`.
13. **Business Rules:** Manual check-out sets `autoCheckedOut = false` and `status = CHECKED_OUT`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"CHECK_OUT","checkOutRequest":{"latitude":19.0760,"longitude":72.8777}}'
```

---

<a id="op-5-3"></a>
### 5.3 Auto Check Out (`AUTO_CHECK_OUT`)

1. **Feature / Module:** Tenant Member (`member/service/attendance` -> `attendance`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Automatically closes an open `PRESENT` session when the member's device exits the gym geofence radius (`AttendanceStatus.AUTO_CHECKED_OUT`).
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "AUTO_CHECK_OUT",
     "autoCheckOutRequest": {
       "latitude": 19.2000,
       "longitude": 72.8777
     }
   }
   ```
   **Validation Rules:** `latitude` and `longitude` required and must be **outside** gym radius; active `PRESENT` session required.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Auto checked out successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:05:00Z",
      "checkOutResponse": {
        "checkOutTime": "2026-11-30T07:05:00Z",
        "autoCheckedOut": true
      }
    }
    ```
11. **Error Responses:** `400 Bad Request` (still inside radius / no active session), `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `MemberAutoCheckOutService`, `AttendanceTrackingServiceImpl`, `FriendStreakService`.
13. **Business Rules:** Sets `autoCheckedOut = true`, `status = AUTO_CHECKED_OUT`, and triggers `FriendStreakHook.onMemberCheckOut`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"AUTO_CHECK_OUT","autoCheckOutRequest":{"latitude":19.2000,"longitude":72.8777}}'
```

---

<a id="op-5-4"></a>
### 5.4 Fetch Attendance History (`FETCH_ATTENDANCE_HISTORY`)

1. **Feature / Module:** Tenant Member (`member/service/attendance` -> `attendance`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Returns `WEEK` (daily), `MONTH` (weekly), or `YEAR` (monthly) attendance summary metrics, session durations, and streaks.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "FETCH_ATTENDANCE_HISTORY",
     "fetchAttendanceHistoryRequest": {
       "attendanceRange": "WEEK"
     }
   }
   ```
   **Validation Rules:** `attendanceRange` required (`WEEK`, `MONTH`, `YEAR`).
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Attendance history fetched successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:10:00Z",
      "attendanceHistoryResponse": {
        "range": "WEEK",
        "percentage": 100,
        "present": 1,
        "absent": 0,
        "restDays": 6,
        "averageSession": "1h 15m",
        "totalHours": "1h 15m",
        "currentStreak": 1,
        "bestStreak": 1,
        "dailyBreakdown": [
          {
            "day": "Mon",
            "date": "2026-11-30",
            "status": "PRESENT",
            "checkInTime": "05:30",
            "checkOutTime": "06:45",
            "duration": "1h 15m"
          }
        ]
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `MemberFetchAttendanceHistoryService`, `AttendanceTrackingServiceImpl`, `AttendanceHistoryCalculator`.
13. **Business Rules:** `WEEK` populates `dailyBreakdown`, `MONTH` populates `weeklyBreakdown`, `YEAR` populates `monthlyBreakdown`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"FETCH_ATTENDANCE_HISTORY","fetchAttendanceHistoryRequest":{"attendanceRange":"WEEK"}}'
```

---

<a id="op-5-5"></a>
### 5.5 Search Member (`SEARCH_MEMBER`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Searches members within the current gym by exact `gymId` first, falling back to top-10 case-insensitive `firstName` / `lastName` matches.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "SEARCH_MEMBER",
     "searchMemberRequest": {
       "query": "MEM-9502"
     }
   }
   ```
   **Validation Rules:** `query` required, non-blank.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Members fetched successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:12:00Z",
      "searchMembersResponse": {
        "members": [
          {
            "name": "Bob Stone",
            "memberId": "2",
            "gymId": "MEM-9502",
            "userId": "2",
            "email": "bob@gym.com"
          }
        ]
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `MemberController`, `SearchMemberService`, `MemberRepository`.
13. **Business Rules:** Exact `gymId` takes precedence over partial name search.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"SEARCH_MEMBER","searchMemberRequest":{"query":"MEM-9502"}}'
```

---

<a id="op-5-6"></a>
### 5.6 Send Friend Request (`SEND_FRIEND_REQUEST`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Sends a `PENDING` friend request to another member in the same gym tenant.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "SEND_FRIEND_REQUEST",
     "sendFriendRequest": {
       "receiverMemberId": 2
     }
   }
   ```
   **Validation Rules:** `receiverMemberId` required; cannot target self, existing friend, or existing active/pending request.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Friend request sent",
      "status": 200,
      "timestamp": "2026-11-30T07:13:00Z"
    }
    ```
11. **Error Responses:** `400 Bad Request` (self-request), `401 Unauthorized`, `403 Forbidden`, `404 Not Found` (receiver not found), `409 Conflict` (already friends / duplicate request).
12. **Implementation References:** `MemberController`, `SendFriendRequestService`, `FriendRequestRepository`.
13. **Business Rules:** Re-opens previously `REJECTED`/`REMOVED` forward rows cleanly to satisfy `uq_fr_sender_receiver`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"SEND_FRIEND_REQUEST","sendFriendRequest":{"receiverMemberId":2}}'
```

---

<a id="op-5-7"></a>
### 5.7 Accept Friend Request (`ACCEPT_FRIEND_REQUEST`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Accepts a `PENDING` incoming friend request and creates bidirectional `custom_friends` records.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "ACCEPT_FRIEND_REQUEST",
     "acceptFriendRequest": {
       "senderMemberId": 1
     }
   }
   ```
   **Validation Rules:** `senderMemberId` required; request must exist in `PENDING` status.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Friend request accepted",
      "status": 200,
      "timestamp": "2026-11-30T07:14:00Z"
    }
    ```
11. **Error Responses:** `400 Bad Request` (not pending), `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `AcceptFriendRequestService`, `CustomFriendRepository`.
13. **Business Rules:** Transactional update of `friend_requests.status` + bidirectional `custom_friends` inserts.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"ACCEPT_FRIEND_REQUEST","acceptFriendRequest":{"senderMemberId":1}}'
```

---

<a id="op-5-8"></a>
### 5.8 Reject Friend Request (`REJECT_FRIEND_REQUEST`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Marks an incoming `PENDING` friend request as `REJECTED`.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "REJECT_FRIEND_REQUEST",
     "rejectFriendRequest": {
       "senderMemberId": 3
     }
   }
   ```
   **Validation Rules:** `senderMemberId` required; request must exist in `PENDING` status.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Friend request rejected",
      "status": 200,
      "timestamp": "2026-11-30T07:15:00Z"
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `RejectFriendRequestService`, `FriendRequestRepository`.
13. **Business Rules:** Only the recipient can reject a pending request.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"REJECT_FRIEND_REQUEST","rejectFriendRequest":{"senderMemberId":3}}'
```

---

<a id="op-5-9"></a>
### 5.9 Remove Friend (`REMOVED_FRIEND`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Ends an active friendship (`FriendRequestStatus.REMOVED`) and removes both bidirectional `custom_friends` records.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "REMOVED_FRIEND",
     "removeFriendRequest": {
       "friendMemberId": 2
     }
   }
   ```
   **Validation Rules:** `friendMemberId` required; accepts `REMOVE_FRIEND` alias as well as `REMOVED_FRIEND`.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Friend removed successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:16:00Z"
    }
    ```
11. **Error Responses:** `400 Bad Request` (not an active friend), `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `RemovedFriendService`, `CustomFriendRepository`.
13. **Business Rules:** Deletes both `(me, friend)` and `(friend, me)` `custom_friends` rows transactionally.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"REMOVED_FRIEND","removeFriendRequest":{"friendMemberId":2}}'
```

---

<a id="op-5-10"></a>
### 5.10 Add Custom Friend Name (`ADD_CUSTOM_NAME`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Saves a personal display nickname (`customName`) for a friend on the caller's `custom_friends` row.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "ADD_CUSTOM_NAME",
     "addCustomNameRequest": {
       "friendMemberId": 2,
       "customName": "Iron Partner"
     }
   }
   ```
   **Validation Rules:** `friendMemberId` required; `customName` required, non-blank, max 100 chars.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Custom name updated successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:17:00Z"
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `UpdateCustomFriendNameService`, `CustomFriendRepository`.
13. **Business Rules:** Only updates the caller's view of the friend (`user_member_id = currentMember`).

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"ADD_CUSTOM_NAME","addCustomNameRequest":{"friendMemberId":2,"customName":"Iron Partner"}}'
```

---

<a id="op-5-11"></a>
### 5.11 Fetch Friend Requests (`GET_FRIEND_REQUESTS`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Lists all `PENDING` received and sent friend requests for the authenticated member.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "GET_FRIEND_REQUESTS"
   }
   ```
   **Validation Rules:** `memberRequestType` required (`GET_FRIEND_REQUESTS`).
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Friend requests fetched successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:18:00Z",
      "friendRequestsResponse": {
        "receivedRequestsList": [
          {
            "name": "Carol Vance",
            "memberId": 3,
            "userId": 3,
            "gymId": "MEM-9503",
            "inGymNow": false,
            "togetherCheckIns": 0,
            "togetherCheckOuts": 0,
            "currentStreak": 0,
            "bestStreak": 0
          }
        ],
        "sentRequestsList": []
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `FetchFriendRequestsService`, `FriendRequestRepository`.
13. **Business Rules:** Queries `FriendRequestStatus.PENDING` in both directions.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"GET_FRIEND_REQUESTS"}'
```

---

<a id="op-5-12"></a>
### 5.12 Friends Dashboard (`GET_MY_FRIENDS`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Returns total friends, pending request counts, live `inGymNow` status (via `AttendanceQueryPort`), custom display names, and shared workout streaks.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "GET_MY_FRIENDS"
   }
   ```
   **Validation Rules:** `memberRequestType` required (`GET_MY_FRIENDS`).
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Friends fetched successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:19:00Z",
      "friendsDashboardResponse": {
        "totalFriends": 1,
        "receivedRequests": 0,
        "sentRequests": 0,
        "friends": [
          {
            "name": "Iron Partner",
            "memberId": 2,
            "userId": 2,
            "gymId": "MEM-9502",
            "inGymNow": true,
            "togetherCheckIns": 1,
            "togetherCheckOuts": 0,
            "currentStreak": 1,
            "bestStreak": 1,
            "lastTogether": "2026-11-30"
          }
        ]
      }
    }
    ```
11. **Error Responses:** `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `FriendsDashboardService`, `AttendanceQueryPort`, `FriendStreakService`.
13. **Business Rules:** Uses `customName` when set; falls back to full name. Uses batched `AttendanceQueryPort.getLiveMemberIds()`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"GET_MY_FRIENDS"}'
```

---

<a id="op-5-13"></a>
### 5.13 Friend Gym-Together Detail (`GET_FRIEND_DETAIL`)

1. **Feature / Module:** Tenant Member (`member/service/friendship`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Returns detailed gym-together statistics (`togetherCheckIns`, `togetherCheckOuts`, `currentStreak`, `bestStreak`, `avgPerWeek`, `friendsSince`, `lastTogether`, `inGymNow`) for one active friend.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "GET_FRIEND_DETAIL",
     "friendDetailRequest": {
       "friendMemberId": 2
     }
   }
   ```
   **Validation Rules:** `friendMemberId` required; target must be in caller's `custom_friends`.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Friend detail fetched successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:20:00Z",
      "friendDetailResponse": {
        "name": "Bob Stone",
        "customName": "Iron Partner",
        "memberId": 2,
        "userId": 2,
        "gymId": "MEM-9502",
        "inGymNow": false,
        "togetherCheckIns": 1,
        "togetherCheckOuts": 1,
        "currentStreak": 1,
        "bestStreak": 1,
        "avgPerWeek": 1.0,
        "friendsSince": "2026-11-30",
        "lastTogether": "2026-11-30"
      }
    }
    ```
11. **Error Responses:** `400 Bad Request` (not in friends list / missing ID), `401 Unauthorized`, `403 Forbidden`, `404 Not Found`.
12. **Implementation References:** `MemberController`, `FriendGymTogetherDetailService`, `AttendanceQueryPort`, `FriendStreakService`.
13. **Business Rules:** `avgPerWeek` divides `togetherCheckIns` by `Math.max(weeksSinceFriends, 1)` rounded to 1 decimal place.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"GET_FRIEND_DETAIL","friendDetailRequest":{"friendMemberId":2}}'
```

---

<a id="op-5-14"></a>
### 5.14 Fetch Current Membership (`FETCH_CURRENT_MEMBERSHIP`)

1. **Feature / Module:** Tenant Member (`member/service/membership`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Returns the member's current `TRIAL` or `PAID` membership title, remaining days, total days, and expiry flag.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "FETCH_CURRENT_MEMBERSHIP"
   }
   ```
   **Validation Rules:** Accepts `FETCH_CURRENT_MEMBERSHIP` and legacy `FECTH_CURRENT_MEMBERSHIP` alias.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Current membership fetched successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:21:00Z",
      "currentMembershipResponse": {
        "type": "PAID",
        "title": "Elite Base",
        "daysLeft": 25,
        "totalDays": 30,
        "expired": false
      }
    }
    ```
11. **Error Responses:** `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `MemberController`, `FetchCurrentMembershipService`, `MemberMembershipRepository`.
13. **Business Rules:** Fetches the member's `MemberMembership` + `MembershipPlan` directly from the database (supporting `TRIAL` and `PAID` plans). When the member has no plan in the database, returns `200 OK` with `"message": "No active plan"` and `currentMembershipResponse` (`type: "NONE"`, `title: "No active plan"`, `daysLeft: 0`, `totalDays: 0`, `expired: true`).

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"FETCH_CURRENT_MEMBERSHIP"}'
```

---

<a id="op-5-15"></a>
### 5.15 Request Membership (`REQUEST_MEMBERSHIP`)

1. **Feature / Module:** Tenant Member (`member/service/membership`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Submits a `PENDING` membership plan / renewal request for admin review.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "REQUEST_MEMBERSHIP",
     "requestMembershipRequest": {
       "planId": 2,
       "note": "Upgrade next month"
     }
   }
   ```
   **Validation Rules:** `planId` required; plan must exist, be `active = true`, and not be a trial plan (`isTrial = false`); duplicate `PENDING` request for same `(userId, planId)` is rejected with `409 Conflict`.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Membership request submitted successfully",
      "status": 200,
      "timestamp": "2026-11-30T07:22:00Z"
    }
    ```
11. **Error Responses:** `400 Bad Request` (null `planId` / inactive plan / trial plan), `401 Unauthorized`, `403 Forbidden`, `404 Not Found` (plan not found), `409 Conflict` (duplicate `PENDING` request).
12. **Implementation References:** `MemberController`, `RequestMembershipService`, `MembershipRequestRepository`.
13. **Business Rules:** Persists `MembershipRequest(status = PENDING, requestDate = Instant.now())`.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"REQUEST_MEMBERSHIP","requestMembershipRequest":{"planId":2,"note":"Upgrade next month"}}'
```

---

<a id="op-5-16"></a>
### 5.16 Fetch Plan Catalog (`FETCH_PLANS`)

1. **Feature / Module:** Tenant Member (`member/service/membership`)
2. **HTTP Method:** `POST`
3. **Endpoint URL:** `http://localhost:8080/api/member`
4. **Purpose:** Returns the gym's active non-trial membership plan catalog (trial and inactive plans are always filtered out) with optional tier, offer, and search filtering.
5. **Authentication & Authorization:** `TENANT_ACCOUNT` Bearer JWT with `ROLE_MEMBER`.
6. **Request Headers:** `Content-Type: application/json`, `Accept: application/json`, `Authorization: Bearer <TENANT_MEMBER_JWT>`
7. **Path Parameters:** None
8. **Query Parameters:** None
9. **Request Payload (`application/json`):**
   ```json
   {
     "memberRequestType": "FETCH_PLANS",
     "fetchPlansRequest": {
       "tier": "ELITE",
       "hasOffer": false,
       "search": "monthly"
     }
   }
   ```
   **Validation Rules:** `fetchPlansRequest` is optional; calling `{"memberRequestType":"FETCH_PLANS"}` returns all active non-trial plans ordered by `finalPrice ASC, durationDays ASC, id ASC`.
10. **Success Response (`200 OK`):**
    ```json
    {
      "message": "Plan catalog fetched successfully",
      "status": 200,
      "timestamp": "2026-11-30T12:15:00Z",
      "planCatalogResponse": {
        "totalPlans": 1,
        "plans": [
          {
            "id": 1,
            "name": "Elite Base",
            "description": "Standard monthly gym access",
            "tierId": 1,
            "tierName": "ELITE",
            "themeKey": "GOLDEN",
            "facilities": ["Cardio", "Weightlifting"],
            "basePrice": 100.00,
            "finalPrice": 100.00,
            "hasOffer": false,
            "durationDays": 30
          }
        ]
      }
    }
    ```
11. **Error Responses:** `401 Unauthorized`, `403 Forbidden`.
12. **Implementation References:** `MemberController`, `MemberFetchPlansService`, `MembershipPlanRepository`.
13. **Business Rules:** Hard-excludes trial plans (`trial = false`) and inactive plans (`active = true`) so members only see purchasable plans.

#### Copy-Pasteable cURL Command
```bash
curl -X POST "http://localhost:8080/api/member" \
     -H "Content-Type: application/json" \
     -H "Accept: application/json" \
     -H "Authorization: Bearer <TENANT_MEMBER_JWT>" \
     -d '{"memberRequestType":"FETCH_PLANS"}'
```

---

<a id="op-5-17"></a>
### 5.17 Live Attendance Real-Time WebSocket Broadcast (`WS /ws`)

1. **Feature / Module:** Reusable Live Attendance Pipeline (`attendance` + `messaging/kafka` + `WebSocketConfig`)
2. **Protocol / Transport:** STOMP over Native WebSocket (`ws://localhost:8081/ws`)
3. **STOMP Subscribe Destination:** `/topic/live-attendance/{tenantDbName}`
4. **Purpose:** Server-to-client push broadcast delivering real-time live gym count and check-in/check-out member updates whenever a member triggers `CHECK_IN`, `CHECK_OUT`, or `AUTO_CHECK_OUT` (via Kafka `attendance-events` -> Redis Hash `gymverse:live:attendance:{tenantDbName}` -> `SimpMessagingTemplate`).
5. **Authentication & Authorization:** Protected at the **HTTP handshake** (`/ws` / `/ws/**`) demanding a valid `TENANT_ACCOUNT` access JWT (`ROLE_TENANT_ADMIN` or `ROLE_MEMBER`) passed via `Authorization: Bearer <TENANT_JWT>` header **or** query param `/ws?token=<TENANT_JWT>` (for browsers). STOMP frames themselves carry no extra auth overhead.
6. **Connection Headers / Query Param:** `Authorization: Bearer <TENANT_JWT>` or `ws://localhost:8081/ws?token=<TENANT_JWT>`
7. **Inbound Client Messages:** None (one-way server broadcast; zero `@MessageMapping` endpoints).
8. **Query Parameters:** `token=<TENANT_JWT>` (optional fallback for browser `WebSocket` clients when `Authorization` header cannot be attached to the HTTP handshake).
9. **Request Payload:** N/A (`SUBSCRIBE` to `/topic/live-attendance/{tenantDbName}`).
10. **Server Broadcast Payload (`LiveAttendanceBroadcast` JSON):**
    ```json
    {
      "tenantDbName": "gymverse_tenant_iron_paradise_1",
      "eventType": "CHECK_IN",
      "liveCount": 14,
      "member": {
        "memberId": 101,
        "gymId": "MEM-101",
        "fullName": "Alice Ray",
        "email": "alice@gym.com",
        "phoneNumber": "+911234567890",
        "checkInTime": "2026-11-30T07:15:00Z",
        "elapsedMinutes": 0
      },
      "timestamp": "2026-11-30T07:15:00Z"
    }
    ```
11. **Error Responses:** `401 Unauthorized` (missing/expired/refresh JWT on `/ws` handshake), `403 Forbidden` (`MASTER_ACCOUNT` token on `/ws` handshake).
12. **Implementation References:** `WebSocketConfig`, `SecurityConfig`, `JwtFilter`, `LiveAttendanceTransactionalRelay`, `LiveAttendanceCacheService`, `LiveAttendanceEventListener`, `AttendanceQueryServiceImpl`.
13. **Business Rules:** Events publish strictly `AFTER_COMMIT`; Redis Hash `HSET`/`HDEL` keeps `liveCount = HLEN` idempotent; initial snapshot loads via HTTP `FETCH_ADMIN_DASHBOARD` / `FETCH_LIVE_ROSTER` (Redis-first with automatic MySQL fallback).

#### Frontend STOMP Client Snippet (`@stomp/stompjs`)
```javascript
const client = new Client({
  brokerURL: `ws://localhost:8081/ws?token=${encodeURIComponent(tenantJwt)}`,
  onConnect: () => {
    client.subscribe(`/topic/live-attendance/${tenantDbName}`, (frame) => {
      const update = JSON.parse(frame.body); // { liveCount, eventType, member, timestamp }
    });
  }
});
client.activate();
```



