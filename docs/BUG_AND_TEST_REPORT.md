# Apex Inventory — Bug & Test Report

**Date:** 2026-11-26  
**Branch:** `fix/usability-logic-docker-e2e` (merged locally into `main`)  
**Stack Under Test:** React/Vite (`:5173`) + Dockerized Spring Boot Inventory Service (`:8080`) + Dockerized Notification Lambda Bridge (`:3000`) + Dockerized PostgreSQL 16 (`:5432`, separate `inventory_db` and `notification_db`)

---

## 1. Bugs Found & Fixed During System Logic Audit

| ID | Reported / Discovered Issue | Root Cause | Fix Applied | Files Changed |
|---|---|---|---|---|
| **BUG-01** | Users cannot click or edit their profile, nor change their password | Frontend sidebar `.profile` and topbar `.top-profile` were static `<div>` elements with no route/UI; backend `UserAdministrationController` was admin-only and lacked self-service profile/password endpoints. | Added `GET /api/v1/auth/me`, `PATCH /api/v1/auth/me`, and `POST /api/v1/auth/change-password` in `AuthenticationController` / `InventoryAuthenticationService` / `InventoryUserRepository`; added `/profile` (`ProfilePage.jsx`) and clickable profile links in sidebar and topbar. | `AuthenticationController.java`, `InventoryAuthenticationService.java`, `InventoryUserRepository.java`, `ProfilePage.jsx`, `App.jsx` |
| **BUG-02** | Cannot set the low-stock threshold (`minimumQuantity`) when creating or editing a product | `CatalogueRequests.CreateProduct` and `UpdateProduct` omitted `minimumQuantity`, `CatalogueRepository` never wrote `branch_inventory.minimum_quantity`, and the Products modal had no threshold input (leaving every product's minimum stuck at `0`). | Added optional `minimumQuantity` (validated `>= 0`, max 3 decimals) to `CreateProduct`, `UpdateProduct`, `CatalogueRules`, `CatalogueService`, and `CatalogueRepository`; added **Unit price ($)** and **Low-stock threshold (branch minimum)** inputs to the Products modal. | `CatalogueRequests.java`, `CatalogueRules.java`, `CatalogueService.java`, `CatalogueRepository.java`, `App.jsx` |
| **BUG-03** | Finishing stock to `0` did not clearly show `OUT_OF_STOCK` in Stock Operations or filterable status in Products | `StockResult` omitted the server-computed `status` (`IN_STOCK` / `LOW_STOCK` / `OUT_OF_STOCK`), `StockOperations` success banner only printed numeric quantity without a status badge, and `Products` ignored `?status=low` from the Dashboard. | Added `status` to `StockResult` (`StockService`); updated `StockOperations` to display live `<Status>` badges in both the product context card and confirmation banner; added status filter tabs (`All`, `Low / Out`, `Out of stock`, `In stock`) and `?status=low` support in `Products`. | `StockResult.java`, `StockService.java`, `App.jsx` |
| **BUG-04** | Stock Operations did not clearly show or let the user pick which branch receives stock | `StockOperations` relied silently on `sessionStorage.getItem('apex.branchId')` from the header `BranchSwitcher`; newly created branches didn't refresh `BranchSwitcher`; multiple branches left `apex.branchId` unset causing `400` errors. | Added an explicit **Target branch** `<select>` inside `StockOperations` synced with `BranchSwitcher`, included the target branch name in the confirmation banner, auto-selected the first active branch when none is stored, and dispatched `apex:branches-updated` from `Branches.jsx`. | `App.jsx`, `BranchSwitcher.jsx`, `Branches.jsx` |
| **BUG-05** | Server validation/conflict error details were hidden behind generic `Request failed (400)` | `frontend/src/api.js` threw `Request failed (status)` without reading `detail` or `message` from the JSON response body, and reloaded `/login` on `401` even during login attempts. | Updated `api.js` to extract `body.detail || body.message` from error responses and avoid reloading on `/auth/login` `401`. | `frontend/src/api.js` |
| **UX-01** | No onboarding walkthrough for first-time users | New users had no guided introduction to branch scope, thresholds, stock operations, or profile settings. | Added `WalkthroughModal.jsx` (auto-opens on first visit to `/` per user ID, replayable anytime via `?` Help button or Profile page). | `WalkthroughModal.jsx`, `App.jsx`, `ProfilePage.jsx`, `styles.css` |
| **BUG-06** | Notification `DataSourceFactory` failed to compile against `PGSimpleDataSource` | PostgreSQL JDBC driver was scoped as `runtime` in `notification-service/pom.xml`. | Promoted PostgreSQL driver to compile dependency and verified normalized database name. | `services/notification-service/pom.xml` |
| **BUG-07** | HTTP integration tests failed when depending on repackaged Spring Boot JAR; JWT fixture expired | Repackaged JAR layout hid classes; fixture seeded before Flyway ran; non-URL issuer. | Moved HTTP integration tests into `inventory-service` test source set; fixed-clock JWT validator and HTTPS issuer. | `services/inventory-service/pom.xml`, `JwtTokenServiceTest.java`, `InventoryAuthenticationHttpIntegrationTest.java` |
| **BUG-08** | PostgreSQL could not infer nullable search parameter type; invalid `GROUP BY` ordering | Nullable JDBC parameter binding and SQL `GROUP BY` clause order in category count query. | Corrected `GROUP BY` ordering, explicit parameter typing, and row-mapper overload. | `CatalogueRepository.java` |
| **BUG-09** | Notification processor assumed wrong user/role columns and untyped nullable JSON | Used `full_name`/`role_id` instead of `display_name` + `user_roles` join; untyped nullable JSON. | Fixed SQL joins to `user_roles`/`display_name` and explicitly typed nullable PostgreSQL JSON. | `NotificationEventProcessor.java`, `InventoryUserRepository.java` |
| **BUG-10** | Manual login returned `400` (`DelegatingPasswordEncoder`); Notification container exited with `jdk.compiler` error | Seeded BCrypt hash lacked `{bcrypt}` prefix; JRE-only Docker image tried to source-launch `.java`. | Added `{bcrypt}` prefix to seeded admin password; pre-compiled `NotificationBridgeServer.java` into JRE image. | `services/notification-service/Dockerfile`, `docker/notification-bridge/` |

> Full spreadsheet export with all 87 test cases (16-column template) and all 11 bugs: [`docs/Apex_Inventory_Test_Execution_Report.xlsx`](./Apex_Inventory_Test_Execution_Report.xlsx)

---

## 2. Prior Tests Executed by Codex (Recorded in `AI_COLLABORATION.md`)

| Slice | Command / Scope | Result | Details |
|---|---|---|---|
| **Slice 1 — Database Foundation** | `.\mvnw.cmd -B -ntp -pl services/database-support,services/inventory-service,services/notification-service -am test` | **PASS** (11 tests) | 5 database-support, 3 inventory config, 3 notification config tests. |
| **Slice 1 — DB Migrations** | `.\mvnw.cmd -B -ntp -pl services/database-integration-tests -am test` | **PASS** (5 integration tests) | Flyway V1 migrations on PostgreSQL 16.15, isolation, constraints, idempotency. |
| **Slice 2 — Auth & RBAC** | `.\mvnw.cmd -B -ntp clean package` | **PASS** (33 tests: 21 unit, 12 integration) | RS256 JWT, login, role claims, JWKS, Testcontainers HTTP/security tests. |
| **React Frontend Foundation** | `npm --prefix frontend test` & `build` | **PASS** (2 tests) | Login session and `/api/notifications` routing. |
| **Branch Management & Scope** | `.\mvnw.cmd -B -ntp clean package` & `npm test` | **PASS** (44 backend, 3 frontend) | V3 branch schema, isolation, admin global scope, branch switcher. |
| **Shared Catalogue API** | `.\mvnw.cmd -B -ntp clean package` & `npm test` | **PASS** (49 backend, 3 frontend) | Categories, products, SKU uniqueness, branch-specific stock projection. |
| **Stock Operations & Outbox** | `.\mvnw.cmd -B -ntp clean package` & `npm test` | **PASS** (55 backend, 3 frontend) | Atomic stock/movement/outbox writes, rollback trigger test, concurrency lock. |
| **Outbox Dispatcher** | `.\mvnw.cmd -B -ntp clean package` | **PASS** (all 5 modules) | `SKIP LOCKED` lease claims, bounded exponential retry, Lambda async adapter. |
| **Notification Lambda & API** | `.\mvnw.cmd -B -ntp clean package` | **PASS** (all 5 modules) | Event fanout, idempotency, JWT `sub` isolation, read/resolve PATCH APIs. |
| **Reports & Dashboard** | `.\mvnw.cmd -B -ntp clean package` & `npm test` | **PASS** (64 backend, 4 frontend) | Valuation, movement trends, replenishment, dead stock, CSV/PDF export. |
| **User Management** | `.\mvnw.cmd -B -ntp clean package` & `npm test` | **PASS** (69 backend, 5 frontend) | Admin user CRUD, password hashing, last-admin concurrent protection. |

---

## 3. New Tests Executed After Our Fixes

| Layer | Command | Result | What Was Verified |
|---|---|---|---|
| **Backend Unit & HTTP/DB Integration** | `.\mvnw.cmd -B -ntp clean package` | **PASS** (exit 0, all 5 Maven modules) | Includes new `CatalogueRulesTest.validatesOptionalMinimumQuantity`, `InventoryAuthenticationHttpIntegrationTest.anyAuthenticatedUserCanUpdateOwnProfileAndChangePassword`, and `InventoryAuthenticationHttpIntegrationTest.productMinimumThresholdAndOutOfStockTransitionWorkPerBranch` against Testcontainers PostgreSQL 16.15. |
| **Frontend Unit & Build** | `npm --prefix frontend test -- --run` & `npm --prefix frontend run build` | **PASS** (7/7 Vitest tests, 2166 modules built) | Added tests for `/profile` displayName + password change, Product `unitPrice` + `minimumQuantity` creation, and `StockOperations` target branch + `OUT_OF_STOCK` status badge. |
| **Dockerized Backend Stack** | `docker compose up -d --build` | **PASS** (3 containers running) | `apex-postgres` (healthy, `:5432`), `apex-inventory-service` (`:8080`, outbox enabled), `apex-notification-service` (`:3000`). |
| **Live End-to-End (E2E) Test** | `node scripts/e2e-smoke.mjs` against `http://localhost:5173` | **PASS** (8/8 stages) | Verified full live flow through Vite proxy → Docker Inventory → PostgreSQL → Outbox → Docker Notification Lambda → `notification_db`: Login, Profile edit, Password change/re-login, Branch check, Category & Product (`unitPrice=24.50`, `minimumQuantity=5`), `STOCK_IN` (`10` → `IN_STOCK`), `STOCK_OUT` (`4` → `LOW_STOCK`), `STOCK_OUT` (`0` → `OUT_OF_STOCK`), Notification delivery + Mark Read + Resolve, and Dashboard/Reports accuracy. |
