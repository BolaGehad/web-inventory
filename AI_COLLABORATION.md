# Apex Inventory â€” Shared AI Collaboration & Handoff

> **This is the shared working memory for every AI agent.** Every agent must read it before starting and update it before handing work off. Do not rely on private chat history as the project record.

## How every agent must use this file

1. Read the entire current status and the latest handoff entries before acting.
2. Add a task claim before editing: agent/tool name, task, files/modules, start time, and expected verification.
3. Check for overlapping ownership. Do not edit files another agent currently owns without coordinating and recording the handoff.
4. After meaningful progress, update the status, changed files, decisions, test evidence, blockers, and next action.
5. Before ending a session, release the claim or explicitly hand it to another agent.
6. Preserve earlier history. Append new entries; do not erase or rewrite another agent's findings.
7. Never put passwords, API keys, access tokens, private keys, personal data, or production secrets here. Redact logs.
8. If two agents disagree, record both positions and evidence; ask the project owner to decide architecture-impacting conflicts.

## Project baseline

- Product: Apex Inventory Smart Inventory Management System.
- Frontend: owner-supplied Stitch exports are the visual/interaction reference; React source is being created and should preserve its established design system.
- Production edge/static hosting: AWS CloudFront serves the React SPA from S3 and routes API paths to separate origins (owner-approved ADR-008).
- Inventory Management Service: Java + Spring Boot, long-running Kubernetes workload. Owns authentication, JWT/RBAC, products, categories, stock operations, stock movement/audit history, reporting, transactional outbox, and event dispatcher.
- Notification Management Service: AWS Lambda. Owns notification event processing/rules, idempotency, in-app notification creation, listing, unread count, mark-read, resolve, and optional preferences.
- Databases: separate PostgreSQL databases `inventory_db` and `notification_db`, initially on one PostgreSQL server. Separate credentials; each service accesses only its own database. No cross-database foreign keys.
- API paths: `/api/v1/` -> Inventory service; `/api/notifications/` -> API Gateway -> Notification Lambda.
- Inventory -> Lambda: asynchronous AWS Lambda Invoke in production; local SAM HTTP endpoint behind an adapter/configuration switch.
- Outbox: stock quantity update + stock movement + outbox event commit atomically. Notification processing failure must not roll back committed stock operations. Idempotent event handling; threshold-transition events only.
- Notification lifecycle: read and resolved are distinct.
- Explicit exclusions: no separate Authentication microservice, no Kafka/RabbitMQ/other broker, no email/SMS/push, no AI.
- Kubernetes provider, high-availability topology, exact endpoint names, and final schema details are not assumed; verify or ask owner.

## Required instructions and sources

- `AGENTS.md` â€” mandatory project-wide rules.
- `.agent/skills/backend-development-lifecycle/SKILL.md` â€” mandatory analyze/research/implement/unit-test/integration-test/fix gate.
- `DIAGRAM_GUIDE.md` â€” diagram reading order, catalogue, and consistency rules.
- `mermaid/` and `plantuml/` â€” editable architecture source.

## Git repository governance

- Integration branch: `main` unless repository inspection proves otherwise.
- Branch model: short-lived feature branches; no permanent `develop` branch unless owner-approved.
- Branch naming: `<type>/<kebab-case-task>` using `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, or `infra`.
- Commit convention: Conventional Commits (`feat(scope): ...`, `fix(scope): ...`, `test(scope): ...`, etc.).
- Contributors never commit directly to `main`, force-push, or discard unowned changes.
- Every task should be delivered via PR with passing required checks and authorized review. GitHub protection settings must be verified; do not assume they are enabled.
- Parallel agents use separate branches and preferably separate worktrees. Claim file ownership before editing. Only one agent edits this shared file in a shared worktree at a time; simultaneous handoffs go into `agent-handoffs/` for the Integration Maintainer to consolidate.
- Record branch name, base commit, commit hashes, PR URL/ID, test evidence, and handoff status for each task.
- See `.agent/skills/backend-development-lifecycle/SKILL.md` for the full mandatory workflow.

## Git task ledger

| Agent | Task branch | Base commit | Commit(s) | PR | Status |
|---|---|---|---|---|---|
| Codex | `feat/database-foundation` | `d411359` | `7df053c` | Local merge `378828a`; no push | COMPLETE |
| Codex | `feat/inventory-auth` | `c2a8042` | `6db8ba2` | Local merge `e6cd31b`; no push | COMPLETE |

## Current project status

**Overall status:** Repository reconnaissance, database foundation, and Inventory authentication/RBAC foundation are implemented and merged locally. No changes have been pushed.

**Current active task:** No task is claimed by default. Claim below before beginning.

**Known verification status of diagram sources:** Mermaid CLI 12.2.0 rendered 34/35 sources; `12_sequence_stock_operation.mmd` fails to parse because of a semicolon in a message. PlantUML validation remains unavailable because no renderer or JAR is installed.

**Known open decisions / checks:**
- The repository contains static UI exports but no executable React source or UI/API calls to inspect.
- The repository now uses Java 21, Spring Boot 4.2.0 and the Maven Wrapper 3.10.2.
- Docker/Testcontainers is available; PostgreSQL 16.15 integration tests pass.
- Confirm SAM local setup and Lambda runtime/handler conventions.
- Implement and verify CloudFront/S3 behavior and API Gateway route configuration.
- Production Kubernetes provider and production topology remain undecided.
- The owner-approved database baseline is implemented in the V1 migrations.
- Inventory login and RS256 validation are implemented; user provisioning/admin API, branch-scoped inventory APIs, CloudFront/S3 deployment, and notification Lambda remain future work.

## Active task claims

| Agent | Task | Files/modules owned | Started (UTC) | Expected checks | Status |
|---|---|---|---|---|---|
| Codex | Database foundation: schema decisions, independent migrations and database configuration | `services/inventory-service`, `services/notification-service`, `AI_COLLABORATION.md` | 2026-11-26 16:50 UTC | Unit/config checks and migration integration tests against PostgreSQL | COMPLETE |
| Codex | Inventory authentication/RBAC foundation | `services/inventory-service`, related tests/docs, `AI_COLLABORATION.md` | 2026-11-26 17:29 UTC | Unit, PostgreSQL HTTP/security integration, full package | COMPLETE |

## Implementation board

| Slice | Scope | Status | Owner | Unit tests | Integration tests | Notes / next action |
|---|---|---|---|---|---|---|
| 0 | Repository reconnaissance and baseline test run | COMPLETE | Codex | See dated handoffs | See dated handoffs | Inspected Stitch frontend, APIs, migrations, CloudFront/S3 contract and local test commands |
| 1 | Database migrations, separate DBs and credentials | PASS | Codex | 11 passed | 5 passed on PostgreSQL 16.15 | Separate migrations and ownership checks verified against the owner's approved baseline |
| 2 | Inventory authentication, JWT and RBAC | PASS | Codex | 13 passed | 6 HTTP/security tests passed | Login, role claims and API Gateway-compatible RS256 metadata implemented; refresh deferred per owner decision |
| 3 | Product/category APIs | NOT STARTED | Unassigned | Required | Required for API + persistence | Match current React contract |
| 4 | Stock transaction, movement/audit and outbox | NOT STARTED | Unassigned | Required | Required transaction/rollback/concurrency tests | Atomic writes are mandatory |
| 5 | Outbox dispatcher and Lambda invocation adapter | NOT STARTED | Unassigned | Required | Required adapter/local invocation tests | Async; no broker |
| 6 | Notification Lambda processing and API | NOT STARTED | Unassigned | Required | Required persistence/idempotency/API tests | Owns notification_db |
| 7 | CloudFront/S3 + React + backend integration | NOT STARTED | Unassigned | Required where logic exists | Required route/contract smoke tests | Preserve Stitch visual system; owner selected CloudFront/S3 |
| 8 | Reporting | NOT STARTED | Unassigned | Required | Required DB/API tests | Match manager permissions |
| 9 | Kubernetes manifests and runtime verification | NOT STARTED | Unassigned | Config tests as applicable | Deployment/smoke tests | Do not assume cluster provider |
| 10 | CI/CD and infrastructure integration | NOT STARTED | Unassigned | Pipeline/config checks | Build/deploy validation in safe environment | No production deploy without approval |

Statuses allowed: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `PASS`, `PASS WITH APPROVED EXCEPTION`. A blocked/unrun test is never a pass.

## Architecture decisions log

| ID | Decision | Reason / consequence | Status |
|---|---|---|---|
| ADR-001 | Authentication/JWT/RBAC remain inside Inventory Management Service | Avoids an unnecessary third business microservice | Accepted baseline |
| ADR-002 | Inventory and Notification own separate PostgreSQL databases | Enforces service data ownership; same host does not mean shared DB/schema | Accepted baseline |
| ADR-003 | Inventory invokes Notification Lambda asynchronously via transactional outbox | Decouples stock transaction from notification availability | Accepted baseline |
| ADR-004 | No message broker | Explicit project constraint; use Lambda async invocation and outbox dispatcher | Accepted baseline |
| ADR-005 | In-app notifications only | No email/SMS/push delivery in scope | Accepted baseline |
| ADR-006 | Original architecture assumed an installed React frontend behind Nginx | Superseded for production hosting by ADR-008; Stitch exports exist, but no React source was in the clone | Superseded |
| ADR-007 | Production Kubernetes provider is undecided | Avoids inventing cloud/infrastructure commitment | Open |
| ADR-008 | Production React hosting uses CloudFront with an S3 origin; API prefixes use separate CloudFront origins (Inventory and API Gateway/Lambda) | Owner explicitly confirmed AWS static hosting and the Notification Lambda boundary; supersedes ADR-006's Nginx production assumption | Accepted |
| ADR-009 | Branch is a first-class inventory location; users receive explicit branch assignments | Owner confirmed branch-scoped inventory and access because branch management is a core product feature | Accepted |
| ADR-010 | Single PostgreSQL database (`inventory_db`) with schema-level service isolation (`public` for Inventory, `notification` for Notification Lambda) | Owner approved consolidating `notification_db` into `inventory_db` under a dedicated `notification` schema owned by `notification_app` | Accepted |

## Test evidence log

Record actual commands, environment, timestamps, exit codes, and concise output. Link to CI run/build artifacts where available. Never record secrets.

| Date/time (UTC) | Agent | Slice | Command | Result | Evidence / failure summary |
|---|---|---|---|---|---|
| 2026-11-26 17:17 UTC | Codex | Database foundation | `.\mvnw.cmd -B -ntp -pl services/database-support,services/inventory-service,services/notification-service -am test` (Windows PowerShell, Java 21.0.11, Maven Wrapper 3.10.2) | PASS (exit 0) | 11 tests: 5 database-support, 3 inventory configuration, 3 notification configuration; 0 failures/errors/skips. |
| 2026-11-26 17:26 UTC | Codex | Database foundation | `.\mvnw.cmd -B -ntp -pl services/database-integration-tests -am test` (Windows PowerShell, Java 21.0.11, Maven Wrapper 3.10.2, Docker Desktop 29.8.0, PostgreSQL 16.15 via `postgres:16-alpine`) | PASS (exit 0) | 5 integration tests passed; Flyway applied both V1 migrations; service database isolation, schema constraints, notification idempotency and lifecycle fields verified. |
| 2026-11-26 17:55 UTC | Codex | Authentication/RBAC | `.\mvnw.cmd -B -ntp clean package` (Windows PowerShell, Java 21.0.11, Maven Wrapper 3.10.2, Docker Desktop 29.8.0, PostgreSQL 16.15) | PASS (exit 0) | 33 tests total: 21 unit tests, 6 HTTP/security integration tests and 6 migration/database integration tests; 0 failures/errors/skips. All five Maven modules packaged. |

## Handoff log (append-only)

### Initial package handoff
- **Status:** Architecture sources and agent instructions packaged.
- **Created:** `AGENTS.md`, `GEMINI.md`, `DIAGRAM_GUIDE.md`, `.agent/skills/backend-development-lifecycle/SKILL.md`.
- **Next agent must:** read all instructions; inspect actual repository; render/validate Mermaid and PlantUML sources; run baseline tests; update this file with verified facts before backend implementation.
- **Important:** No backend implementation or test pass is claimed by this package handoff.

### New entries
Append each handoff below using this template:

```text
### YYYY-MM-DD HH:MM UTC â€” <agent>
- Task:
- Files/modules changed:
- Repository facts inspected:
- Architecture/API/schema decisions:
- Unit tests: <commands, passed/failed/skipped/blocked>
- Integration tests: <commands, passed/failed/skipped/blocked>
- Other checks:
- Failures and root causes:
- Fixes applied:
- Remaining risks/blockers:
- Next exact action:
- Claim released / handed to:
```

### 2026-11-26 16:48 UTC â€” Codex (repository bootstrap)
- Task: initialize the local clone from the supplied architecture package after the owner confirmed the repository and approved an initial `main` commit.
- Files/modules changed: added the project overview, AGENTS instructions, collaboration log, lifecycle skill at its required path, complete diagram source package, reference-matched architecture specification and diagrams, static Stitch design archive, and root README.
- Repository facts inspected: GitHub repository is public and empty (`isEmpty=true`, no default branch, no remote refs). Local clone: `D:\Restaurant-Inventory-Branches-Management-system`. No React source, backend source, migrations, build files, tests, Nginx, Lambda, or deployment manifests were present in the clone. Existing project materials came from `D:\Inventory_Management_System`.
- Architecture/API/schema decisions: none changed. `DIAGRAM_GUIDE.md` remains absent; `skills/SKILL.md` was copied to `.agent/skills/backend-development-lifecycle/SKILL.md`. The README identifies the Stitch archive as a static design reference, not executable React.
- Unit tests: not applicable; repository had no application code or test configuration.
- Integration tests: not applicable; no services or database configuration existed.
- Other checks: Mermaid CLI 12.2.0 rendered 34/35 source files. `mermaid/12_sequence_stock_operation.mmd` fails at line 13 due to the preceding message's unescaped semicolon. PlantUML validation BLOCKED: no renderer or JAR installed. GitHub CLI confirmed the remote is empty; no push performed.
- Failures and root causes: no GitHub integration branch exists; owner authorized an initial local `main` baseline commit. Missing `DIAGRAM_GUIDE.md` and absent executable frontend remain blockers for the corresponding work.
- Fixes applied: imported existing architecture documentation into the clone; did not modify source diagrams or UI designs.
- Remaining risks/blockers: confirm/restore `DIAGRAM_GUIDE.md`; source React UI is not in the supplied repository or static screen archive; exact API/session contract and proposed role/schema decisions need reconciliation before their dependent slices.
- Next exact action: commit this documentation baseline locally on `main`; create a dedicated feature branch for the first implementation slice; keep all work local per owner instruction.
- Claim released / handed to: documentation bootstrap complete; no feature slice claimed yet.

### 2026-11-26 16:50 UTC â€” Codex â€” task claim
- Task: Slice 1 â€” database foundation, limited to decisions supported by the supplied architecture and a pair of service-owned schemas.
- Branch/base: `feat/database-foundation` from local `main` at `d411359`; all work stays local; no push.
- Owned files/modules: `services/inventory-service/`, `services/notification-service/`, and this collaboration record.
- Acceptance criteria: separate `inventory_db` and `notification_db` migration/configuration boundaries; separate credentials supplied through environment/configuration; no cross-database foreign keys or service access; migrations are repeatable and validated against PostgreSQL.
- Tests planned: unit/config tests for ownership/configuration and integration tests applying each migration set to isolated PostgreSQL databases. Exact commands await official-version/toolchain research and Docker availability check.
- Open schema concern: source ERDs disagree on `username` versus `email`, optional product fields, and role names; avoid resolving these silently.
- Status: in progress; no implementation files edited yet.
### 2026-11-26 16:51 UTC â€” Codex â€” owner decision recorded
- Owner approved the proposed database baseline: email identity; roles; product unit price and decimal quantities; movement actor/type/before/after/reason/time; notification-owned tables with `(event_id, recipient_user_id)` idempotency; no cross-database foreign keys; preferences deferred until actual UI confirmation.
- Research-selected local toolchain: Java 21 (installed), Spring Boot 4.2.0, Maven Wrapper 3.10.2, PostgreSQL 19, Flyway 13.12.2, Testcontainers 2.0.5. Official documentation confirms Java 21 is supported by Boot 4.2 and Lambda; Boot 4.2 supports Maven 3.6.3+; Flyway SQL migrations and PostgreSQL plugin; Testcontainers PostgreSQL + JUnit 5 support.
- References: https://docs.spring.io/spring-boot/system-requirements.html ; https://docs.spring.io/spring-boot/4.2-SNAPSHOT/how-to/data-initialization.html ; https://maven.apache.org/download.cgi ; https://maven.apache.org/tools/wrapper/ ; https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database ; https://java.testcontainers.org/modules/databases/postgres/ ; https://java.testcontainers.org/test_framework_integration/junit_5/ ; https://www.postgresql.org/about/press/ .
- Docker Desktop 29.8.0 Linux engine is running for disposable PostgreSQL integration tests. No production credentials or databases will be used.

### 2026-11-26 17:27 UTC â€” Codex â€” database foundation complete
- Task: implement the first roadmap slice for separate Inventory and Notification PostgreSQL databases, ownership validation, and V1 schema migrations.
- Files/modules changed: Maven multi-module build and wrapper; `database-support`; `inventory-service`; `notification-service`; `database-integration-tests`; PostgreSQL provisioning SQL; environment example, Git ignore, README, database configuration guide, and this log.
- Repository facts inspected: repository has no React source; only static design exports are available. Inventory deployable app supplies a Spring Boot entry point and guarded Flyway configuration; Notification config is kept in its own module. No Nginx integration or API contract was added in this database slice.
- Architecture/API/schema decisions: followed the owner's approved baseline (email identity, roles, product price/decimal quantities, stock movement actor/type/before/after/reason/time; notification-owned tables with `(event_id, recipient_user_id)` idempotency; no cross-database foreign keys; defer notification preferences). Migration test uses PostgreSQL 16.15 (`postgres:16-alpine`), an already cached version supported by the Flyway configuration; an attempted PostgreSQL 18 image pull stalled, and PostgreSQL 19 produced a Flyway newer-than-verified warning despite passing.
- Unit tests: `.\mvnw.cmd -B -ntp -pl services/database-support,services/inventory-service,services/notification-service -am test` â€” PASS, exit 0, 11 tests.
- Integration tests: `.\mvnw.cmd -B -ntp -pl services/database-integration-tests -am test` â€” PASS, exit 0, all module unit suites plus 5 PostgreSQL 16.15 integration tests.
- Other checks: `git diff --check` â€” PASS (line-ending normalization warnings only). Docker Desktop 29.8.0. Tests use disposable Testcontainers and hard-coded fixture credentials only; no secrets or external DBs used.
- Failures and root causes: PostgreSQL driver was initially runtime-only though notification datasource factory compiles against `PGSimpleDataSource`; a datasource URL test asserted the unnormalized URL; PostgreSQL 18 image pull stalled.
- Fixes applied: made notification PostgreSQL driver a compile dependency; tested normalized datasource database name; used cached PostgreSQL 16.15 image after 18 stalled. Earlier pre-research trial on PostgreSQL 19 also passed 5/5 integration checks, but final repeatable test target is PostgreSQL 16.15.
- Remaining risks/blockers: no executable React frontend was present in the supplied repository; confirm/restore missing `DIAGRAM_GUIDE.md`; PlantUML renderer was unavailable during reconnaissance. API, authentication, Nginx, and frontend integration remain future roadmap slices and are intentionally untouched here.
- Next exact action: commit this feature branch locally and merge it locally into `main`; do not push. Next roadmap slice should inspect/settle the API/auth contract against the architecture and the actual frontend when available.
- Claim released / handed to: database foundation complete; no claim on the next slice.

### 2026-11-26 17:29 UTC â€” Codex â€” local merge complete
- Task: finish the owner-approved local-only Git workflow for the database foundation slice.
- Branch and commits: feature commit `7df053c` on `feat/database-foundation`; no-fast-forward merge commit `378828a` on local `main`, based on initial baseline commit `d411359`.
- Verification: unit and integration evidence is recorded above; no files changed during the merge.
- Remote: no push performed. The empty GitHub origin has no `main` branch; local `main` no longer tracks the missing `origin/main` ref.
- Next exact action: continue only with the next roadmap slice after checking the real frontend source/API contract when it becomes available; current checkout is local `main`.
- Claim released / handed to: Slice 1 merged locally; no active claim.

### 2026-11-26 17:29 UTC â€” Codex â€” auth/RBAC task claim
- Task: Slice 2 â€” Inventory-owned authentication and RBAC foundation.
- Branch/base: `feat/inventory-auth` from local `main` at `c2a8042`; owner-directed local-only work, no push.
- Owned files/modules: `services/inventory-service/`, its tests and migrations if contract decisions require them, and this shared handoff.
- Architecture sources reviewed: project overview roles and identity/access section; full Mermaid authentication sequence and logical ERD; PlantUML user/role domain model; reference-matched authentication sequence and domain model. Contract overlap: `/api/v1/auth/login` is established; email identity is owner-approved; token response differs across diagrams, and the actual React source is absent.
- Acceptance criteria: email/password login through Inventory; disabled/unknown users receive the same safe 401; stored passwords use an adaptive one-way encoder; JWT validation/RBAC remain in Inventory; no self-registration or refresh flow.
- Planned unit tests: credential validation, enabled/disabled accounts, invalid password, user-not-found equivalence, JWT claim/expiry, role authorization, password encoding.
- Planned integration tests: real Spring HTTP/security path with Testcontainers PostgreSQL, migration, valid/invalid login, protected route authorization, and inactive user denial.
- Research: version-matched Spring Security docs and Spring Boot 4.2.0 dependency coordinates; AWS API Gateway native JWT authorizer requires RSA-based signatures and an OIDC discovery document with a reachable JWKS URL.
- References: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html ; https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html ; https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html ; https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-jwt-authorizer.html .
- Owner decisions: access JWT in JSON only, no refresh cookie/endpoint for now; canonical role IDs `INVENTORY_STAFF`, `INVENTORY_MANAGER`, and `SYSTEM_ADMINISTRATOR`; enforce only documented responsibilities. The role IDs are approved, while frontend response and role-display compatibility remain unverified because React source is absent.
- Status: implementation and tests complete; local commit/merge remains.
- Claim released / handed to: this slice is ready for local commit and merge; no push.

### 2026-11-26 17:55 UTC â€” Codex â€” authentication/RBAC slice verified
- Task: implement Inventory-owned login, RS256 access tokens, role authorities and public JWKS/discovery metadata.
- Files/modules changed: Inventory auth controller/service/repository/DTOs; JWT key/encoder/decoder/security configuration; discovery endpoints; Inventory V2 role/email migration; Testcontainers HTTP integration tests; database integration test resources; environment example; README and auth/database configuration docs; collaboration log.
- Repository/architecture facts: documented login path is `POST /api/v1/auth/login`; owner confirmed access-token-only JSON and the three project role identifiers. Native API Gateway JWT authorizers require RSA/ECDSA and issuer OIDC discovery/JWKS; this is why signing uses RS256. No executable React frontend or Nginx config exists in the repository, so UI response compatibility remains unverified.
- Unit tests: `.\mvnw.cmd -B -ntp -pl services/database-support,services/inventory-service -am test` â€” PASS, 13 Inventory/database-support unit tests at the time of that run. The final clean package reran all test suites after the HTTP integration test was moved into the Inventory test source set.
- HTTP/security integration tests: `InventoryAuthenticationHttpIntegrationTest` â€” 6 passed on Testcontainers PostgreSQL 16.15; verified email normalization, login/profile, disabled/unknown/wrong-password responses, bearer validation, audience enforcement, RBAC and public-only JWKS.
- Database integration tests: `DatabaseMigrationTest` â€” 6 passed on PostgreSQL 16.15; verified both service migration sets, seeded role IDs, case-insensitive email uniqueness, schema constraints, database separation, notification idempotency and lifecycle fields.
- Full build: `.\mvnw.cmd -B -ntp clean package` â€” PASS, exit 0; 33 tests total (21 unit, 12 integration) and five modules packaged. Docker Desktop 29.8.0; Java 21.0.11; Maven Wrapper 3.10.2.
- Failures and root causes: an initial JWT unit-test instant was expired against the decoder's system clock; a non-URL issuer was invalid; an integration fixture attempted to insert users before Flyway ran; the first package run exposed Spring Boot's repackaged jar layout when integration tests depended on application classes.
- Fixes applied: fixed-clock timestamp validator and HTTPS issuer; moved fixture seeding after context migration; moved HTTP integration tests into the Inventory service test source set; copied migration resources directly into the DB integration-test module rather than depending on the repackaged executable jar. Final clean package passes.
- Remaining risks/blockers: login response and role semantics have not been checked against the missing frontend. The repository does not yet provide user registration or an administrative user-provisioning API; account provisioning remains an operator/integration task. Issuer/JWKS paths must be exposed publicly through eventual deployment routing before API Gateway uses them.
- Next exact action at that time: commit `feat/inventory-auth` locally and merge it into local `main`; no push.
- Claim released / handed to: authentication/RBAC slice implementation and tests complete.

### 2026-11-26 17:56 UTC â€” Codex â€” local authentication merge complete
- Branch and commits: feature commit `6db8ba2` on `feat/inventory-auth`; no-fast-forward merge commit `e6cd31b` on local `main`, based on `c2a8042`.
- Verification: clean package gate passed before merge; merge introduced no additional file changes.
- Remote: no push performed per owner direction; local `main` has no upstream tracking branch.
- Next exact action: start the next roadmap slice on a new local feature branch. Keep the missing React source, initial user provisioning, Nginx/API Gateway routing, and notification authorization contract visible before implementing their dependent routes.
- Claim released / handed to: authentication/RBAC foundation merged locally; no active claim.
### 2026-11-26 â€” Codex â€” React UI alignment claim
- Task: implement the supplied Stitch UI as the product frontend and correct gaps against the Apex Inventory capabilities/roadmap.
- Branch/base: `feat/react-frontend-foundation` from local `main` at `a26955a`; local-only per owner direction, no push.
- Owned paths: new frontend package, Stitch design reference, architecture documentation/diagram source, and this handoff; backend slices must follow lifecycle tests.
- Verified facts: current clone contains no React package/source and no Nginx config. The owner-supplied Stitch folder contains 16 screen exports (HTML + PNG) and `apex_inventory/DESIGN.md`. Backend currently has DB migrations and auth only; catalogue, stock, notification APIs, reporting, and user-management APIs are not implemented.
- Acceptance: preserve Stitch visual tokens and screen intent; wire the real auth and any completed API slices; do not represent mock data as live data; provide clear usable routes for dashboard, products, categories, stock operations/history, notifications, reports, and users; run frontend build/lint tests and integration/API checks appropriate to each completed backend slice.
- Current status: React app foundation is implemented; Stitch HTML button text and screen exports informed routes and controls. The source has 16 screens; its dashboard sample metrics and industrial warehouse/supplier copy are mock concepts, not live data. Owner confirmed CloudFront/S3 hosting and Notification APIs through API Gateway/Lambda, superseding the earlier Nginx assumption.
- Owner decision: add branch-scoped inventory and access. Proposed model for the next database slice: shared product/category catalogue; stock quantity/minimum, movements and reports scoped by branch; staff/managers limited to assigned branches; system administrators have global scope. Confirmed by owner on 2026-11-26.
- Implemented: React/Vite entry, responsive shell, dashboard/catalogue/categories/stock/movement/report/notification/user routes, access-token login, product details, API client, individual notification read/resolve actions via `/api/notifications/*`, and local API proxy config. Unimplemented API pages show explicit empty/unavailable states, never fake live records.
- Architecture docs and diagrams: recorded CloudFront/S3 private SPA origin and separate Inventory and API Gateway/Lambda path origins; updated Nginx assumptions in Mermaid and PlantUML sources and made the stock sequence branch-scoped. 18 modified Mermaid sources rendered. PlantUML renderer is unavailable, so updated PlantUML files are source-reviewed only.
- Frontend checks: `npm --prefix frontend run build` â€” PASS; `npm --prefix frontend test` â€” PASS (2 tests: login request/session and notification API routing). The first test run lacked a DOM environment; jsdom was configured and all tests passed on rerun. Build emits dependency-level `use client` warnings from React Router/Lucide under Vite/Rolldown.
- Remaining: product/category/branch/stock/report/user APIs and Notification Lambda are not implemented; AWS resources are not deployed. The full frontend/backend/database app is not running yet.
- Next action: commit and locally merge this UI/hosting-contract slice. Then create a dedicated branch-management/schema/RBAC feature branch before catalogue APIs. No push.
- Local merge complete: feature commit `89061a5` merged as `c15fe3f` on local `main`; no push. React checks and Mermaid render evidence are recorded above. Claim released.

### 2026-11-26 â€” Codex â€” branch management and scope claim
- Task: introduce first-class restaurant branches, branch memberships, and branch access policy before catalogue/stock APIs.
- Branch/base: `feat/branch-management-scope` from local `main` at `2a12bef`; no remote `main` exists, owner authorized local-only commits/merges, no push.
- Owned paths: Inventory Flyway migration/repository/service/controller/security tests, branch diagrams and data-model docs, frontend branch-context wiring if contracts are ready, and this handoff.
- Owner decisions: branch-scoped inventory and user access; branch selection must be enforced server-side. Product/category records are shared; stock quantities/minimums, movement history, and reports are branch-scoped. Staff/managers are assignment-scoped; system administrators are global.
- Acceptance: branches are manageable by system administrators; authenticated users only discover/access assigned branches except global admins; assignments are validated and transactionally replaced; active branch context has a documented header/API contract for downstream APIs; migration safely represents existing single-scope stock; branch isolation is verified through HTTP and PostgreSQL integration tests.
- Research: official Spring Security method authorization, Spring Framework transaction management, and PostgreSQL constraint documentation consulted; see links in final handoff.
- Status: implementation plan and schema migration strategy being finalized. `DIAGRAM_GUIDE.md` is referenced by repo instructions but absent in the clone; relevant source diagrams have been read and will be updated.


### 2026-11-26 — Codex — branch management and scope slice verified
- Branch/base: `feat/branch-management-scope` from local `main` at `2a12bef`; owner-approved local commits and merges only; no push.
- Implemented: Flyway V3 branch and membership schema; safe migration of legacy stock/movements into `MAIN`; branch inventory table; branch CRUD and assignment APIs; role checks, assigned-branch filtering, unauthorized branch concealment, admin global scope, transactional membership replacement; React branch switcher and branch administration page; branch ID context header; corrected product creation form to keep stock out of shared catalogue.
- Architecture records updated: project overview and backend skill local-only workflow; branch API contract; Mermaid logical/physical ERDs, site map; PlantUML domain/container diagrams. `DIAGRAM_GUIDE.md` remains absent. PlantUML renderer unavailable, so PlantUML changes were source-reviewed.
- Research: Spring Security method authorization, Spring transaction management, and PostgreSQL constraints official references reviewed.
- Unit + HTTP integration: `InventoryAuthenticationHttpIntegrationTest` 10, auth unit suites 10, `BranchRulesTest` 3 and `BranchServiceTest` 3; all passed. HTTP tests verify assignment isolation, role access, admin branch lifecycle/global visibility, concealed non-member details, and assignment validation.
- Database integration: `DatabaseMigrationTest` 7 passed, including V2-to-V3 legacy data backfill and constraints.
- Full backend gate: `\.\mvnw.cmd -B -ntp clean package` — PASS, 44 tests total across five Maven modules, Testcontainers/PostgreSQL 16.15, zero failures/errors/skips.
- Frontend gate: `npm test` — PASS (3 tests); `npm run build` — PASS. Build has dependency-level Rolldown warnings for `use client` directives in React Router/Lucide. `git diff --check` — PASS.
- Initial failures fixed during slice: invalid overlength branch fixture code, duplicate branch fixture names, and malformed duplicated SQL alias; all relevant suites reran successfully.
- Current full app status: not complete or deployed. Branch APIs/UI are now functional; catalogue, stock/movement APIs, reports, user administration, Notification Lambda/API Gateway integration/deployment, and AWS CloudFront/S3 infrastructure remain roadmap work.
- Next exact action: commit this slice on `feat/branch-management-scope`, merge locally into `main`, then start the next roadmap slice on a fresh local feature branch.


### 2026-11-26 — Codex — catalogue API slice claim
- Task: implement shared category/product catalogue APIs with branch-specific inventory projections and React compatibility.
- Branch/base: `feat/catalogue-api` from local `main` after branch merge `cf2c14f`; local-only commits/merges, no push.
- Owned paths: Inventory catalogue controller/service/repository/DTOs and tests, React product/category contract adjustments/tests, API contract documentation, this handoff.
- Acceptance: authenticated category/product list/detail/create/update/archive operations; validate shared catalogue fields; per-branch product stock values only appear when an authorized `X-Branch-Id` context is supplied; stock values are sourced from `branch_inventory`; category product counts and frontend field names match; duplicate keys, invalid values and missing entities return appropriate HTTP errors.
- Planned tests: service unit tests for validation; Testcontainers HTTP/PostgreSQL integration for category/product CRUD, branch isolation/context and authorization; frontend tests for updated request/response contract; full Maven and frontend gates.
- Research before coding: consult official Spring MVC validation, JdbcTemplate transaction, and PostgreSQL documentation matching project dependency versions.
- Current status: implementation and unit/HTTP checks completed. Official references consulted: Spring MVC request-body validation (https://docs.spring.io/spring/reference/7.0/web/webmvc/mvc-controller/ann-methods/requestbody.html); Spring JDBC core (https://docs.spring.io/spring-framework/reference/data-access/jdbc/core.html); PostgreSQL constraints (https://www.postgresql.org/docs/current/ddl-constraints.html).


### 2026-11-26 — Codex — shared catalogue API slice verified
- Branch/base: `feat/catalogue-api` from local `main` after merge `cf2c14f`; owner-approved local commits/merge; no push.
- Implemented: shared categories and products; category counts; category create/update; product search/detail/create/update/deactivation; strict SKU/name/description/price validation; manager/admin write roles; product stock projections from selected branch; branch membership validation on list/detail/update and on create when branch context is supplied. Product creation stores only shared catalogue fields and optionally initializes a zeroed branch stock row.
- React: products/categories now use live APIs; product list shows active/inactive and selected-branch quantities; managers/admins can add/edit products, including activation; category managers can create/edit categories. Staff remain read-only in the UI and API.
- Contract: `docs/architecture/catalogue-api.md`. Branch authorization remains in `docs/architecture/branch-scope.md`.
- Unit tests: `CatalogueRulesTest` — 4 passed.
- HTTP + PostgreSQL integration: `InventoryAuthenticationHttpIntegrationTest` — 11 passed; verifies manager writes, staff denial, category duplicate conflict/count, product CRUD, shared products with branch-specific zero-stock projection, missing branch context, and invalid price response.
- Full backend gate: `\.\mvnw.cmd -B -ntp clean package` — PASS; 49 tests total across five Maven modules, Testcontainers/PostgreSQL 16.15, zero failures/errors/skips.
- Frontend gate: `npm test` — PASS (3 tests); `npm run build` — PASS. Build still prints dependency-level Rolldown `use client` directive warnings from React Router/Lucide. `git diff --check` — PASS.
- Initial failures found and fixed: ambiguous category row-mapper overload, invalid `GROUP BY` filter ordering, PostgreSQL unable to infer nullable search parameter type, and an assertion over-specific about numeric JSON scale. All relevant suites reran and passed.
- Current full app status: app is not complete or deployed. Catalogue, auth, branches, and database foundation are present. Stock operations/movements/outbox, notification Lambda/API, reports, administrative user UI/API, and AWS hosting resources remain.
- Next exact action: commit this slice on `feat/catalogue-api`, merge locally into `main`, then continue with branch-scoped stock operations and movement history.


### 2026-11-26 — Codex — stock operations and movement history slice claim
- Task: implement atomic branch-scoped stock-in, stock-out, signed adjustments, movement history, and threshold-transition outbox creation.
- Branch/base: `feat/stock-operations` from local `main` after catalogue merge `e0dd095`; owner-approved local commits/merge; no push.
- Owned paths: Inventory stock/movement controller, service and repository; unit and PostgreSQL HTTP integration tests; React Stock Operations and Movement screens; API contract docs and this handoff.
- Accepted behavior derived from overview/diagrams/Stitch HTML: stock in/out use positive input quantities; adjustment is a signed delta; resulting inventory cannot go below zero; movement captures before/after/delta, type, branch, actor, reason, reference, and time; updates and movement/outbox writes are one DB transaction; requests lock branch_inventory rows; all operations require the authenticated user's accessible active branch.
- Threshold event: create a durable outbox event in the same transaction when an operation enters LOW_STOCK or OUT_OF_STOCK from a different state. Dispatching remains roadmap slice 6. No owner decision exists for recovery notifications or adjustment approval threshold; implement only clear no-negative and audit-reason rules from the docs, avoid the mock HTML sample's arbitrary numeric rules.
- Planned verification: unit tests for quantity/type transitions and threshold classification; Testcontainers HTTP/PostgreSQL integration for transactionality, authorization/branch isolation, insufficient stock, rollback, movement history, and concurrent stock changes; frontend unit/build tests and full reactor gate.
- Current status: stock service and integration tests implemented and passing; React forms/history wired; full verification completed.


### 2026-11-26 — Codex — stock operations and movement history slice verified
- Branch/base: `feat/stock-operations` from local `main` after merge `e0dd095`; local-only workflow; no push.
- Implemented: `POST /api/v1/stock-movements` and `GET /api/v1/stock-movements`; positive stock-in/out amounts become signed deltas, adjustments accept signed delta and require reason, branch/product row is created when needed and locked `FOR UPDATE`, stock may not become negative, actor/branch/reference/reason/before/after/time are recorded. LOW/OUT transitions create a `STOCK_THRESHOLD_TRANSITION` outbox row atomically with quantity and movement; delivery is deferred to dispatcher slice.
- UI: functional stock operation form for all three modes, live product/branch quantities, validation feedback, movement history table and product filter. Branch changes trigger refetches on branch-scoped screens. Stitch palette/layout retained.
- Documentation: `docs/architecture/stock-api.md`; updated Mermaid stock DFD and activity sources to use branch_inventory. Product and category API contracts remain documented separately.
- Unit tests: `StockRulesTest` — 4 passed (type/sign rules, precision, nonnegative quantity, threshold state, required adjustment reason).
- HTTP/PostgreSQL integration: `InventoryAuthenticationHttpIntegrationTest` — 13 passed; stock scenarios verify trigger-forced rollback after quantity update, movements, threshold event count, negative-stock conflict, invalid adjustment, unauthorized branch denial, and concurrent stock-out serialization (only one of two 4-unit withdrawals from five units succeeds).
- Full backend gate: `\.\mvnw.cmd -B -ntp clean package` — PASS; 55 tests across five Maven modules; zero failures/errors/skips. PostgreSQL/Testcontainers ran successfully.
- Frontend: `npm test` — PASS (3 tests); `npm run build` — PASS, with only existing third-party Rolldown directive warnings. `git diff --check` passes after handoff update.
- Initial issue/fix: early stock source generation invocation referenced a script-local path variable before setting it; corrected before compilation. Subsequent full tests passed. Expected 500 log output in one integration scenario comes from the deliberately failing PostgreSQL trigger that proves transaction rollback; assertion and suite pass.
- Remaining: dispatcher and Lambda still do not consume these outbox rows; notification inbox, reports, dashboard summary, user provisioning, infrastructure, and the local all-in-one deployment are unfinished. The complete application is not yet running.
- Next exact action: commit stock slice on `feat/stock-operations`, merge locally into `main`, then implement outbox dispatch and Notification Lambda/API integration on a fresh feature branch.


### 2026-11-26 — Codex — outbox dispatcher slice claim
- Task: implement reliable transactional-outbox dispatch to Notification Lambda asynchronously without coupling notification availability to stock writes.
- Branch/base: `feat/outbox-dispatcher` from local `main` after stock merge `3a02615`; local-only commits/merge, no push.
- Owned paths: inventory outbox migration/repository/dispatcher and invocation adapters; unit and PostgreSQL integration tests; dispatch contract documentation and this log.
- Design: stable event ID equals outbox row ID; claim rows with PostgreSQL `FOR UPDATE SKIP LOCKED` leases, perform network invocation outside DB transactions, and mark accepted/retry/terminal failure afterward. Retry only invocation acceptance errors with bounded exponential delay (5 attempts then `FAILED`); Lambda's own async retries/failure destination govern post-acceptance delivery. Expired leases are reclaimable; duplicate invocations remain possible and require Lambda idempotency by event ID.
- Invocation: AWS SDK Lambda `Event` mode in AWS; SAM's local Lambda endpoint via SDK endpoint override and dummy local credentials. Dispatcher disabled by default unless explicitly configured, to avoid accidental invocation in tests/dev.
- Planned verification: policy/adapter unit tests; Testcontainers PostgreSQL claim/lease/concurrency/retry/terminal-state integration tests; existing atomic stock/outbox integration regression; full Maven reactor. Research AWS official Invoke and SAM local endpoint docs.
- Research consulted: AWS Lambda Invoke API (async uses `Event`; acceptance is a 202 response) and AWS SAM `sam local start-lambda` (SDK-compatible local Lambda endpoint): https://docs.aws.amazon.com/lambda/latest/api/API_Invoke.html and https://docs.aws.amazon.com/serverless-application-model/latest/developerguide/using-sam-cli-local-start-lambda.html.
- Implemented: V4 lease columns/status constraint/index; stable event UUID equals payload `eventId`; leased `SKIP LOCKED` claims; claim-token guarded acceptance/failure; bounded exponential retry to `FAILED`; AWS SDK async Lambda invocation and optional SAM endpoint override; scheduled dispatcher disabled by default; dispatch contract and diagram updates.
- Verification: focused inventory service reactor tests passed (43 tests across service/support); outbox PostgreSQL integration covers exclusive active lease, retry state/attempt tracking, and successful acceptance state. Full `.\\mvnw.cmd -B -ntp clean package` passed all five Maven modules including database migration integration (7 tests); zero failures/errors/skips. `git diff --check` passed. Initial stale test SQL failure corrected and the full gates passed after correction.
- Scope boundary: Notification Lambda handler/API Gateway inbox, production async failure destination/IAM, dashboards/alerts/reconciliation tooling, and all-in-one local startup/deployment remain subsequent roadmap work; complete app still is not running/deployed.


### 2026-11-26 — Codex — notification Lambda/API slice claim
- Task: consume stock threshold events idempotently into `notification_db`, and implement the `/api/notifications` list/unread/read/resolve contract used by React.
- Branch/base: `feat/notification-lambda` from local `main` after merge `b08687d`; local-only commit/merge, no push.
- Owned paths: Notification Lambda handlers/persistence/tests/SAM template, inventory event recipient contract, API docs, and this log.
- Decisions from source: recipients are branch-assigned users plus system administrators, IDs are included by Inventory in the event so Notification Lambda never reads `inventory_db`; no email/SMS (excluded by architecture); `is_read` and `is_resolved` stay independent; recovery transitions are meaningful in-app events.
- Security: API Gateway HTTP API JWT authorizer validates tokens against Inventory issuer/JWKS and audience; Lambda derives `recipient_user_id` only from authorizer `sub` claim and never accepts a user ID from query/body. Only Gateway should have permission to invoke the API handler; event processor has separate invoke permission for Inventory.
- Acceptance/tests: event schema validation, recipient fanout, event/recipient duplicate safety, API claim identity enforcement and owner isolation, separate read/resolve updates; unit, PostgreSQL integration, handler/API tests, then full Maven gate.
- Research: AWS Java Lambda handler/runtime docs and SAM local endpoint docs. Source analyzed includes Stitch notification screen and React `Notifications` component/API usage.
- Implemented: Java 21 Lambda event and API handlers; transactional idempotent event fanout; branch-assigned and system-admin recipient IDs in Inventory outbox payloads; recovery transitions; V5 backfill for prior pending payloads; GET list/unread count and PATCH read/resolve APIs; JWT subject ownership enforcement; SAM HTTP API with JWT authorizer, VPC connectivity, and SQS async failure destination; React notification route/shape compatibility; notification contract docs and diagrams.
- Verification: unit + Testcontainers service/API integration pass; event payload recipient assertions in Inventory HTTP/PostgreSQL integration pass. Full `\\.\\mvnw.cmd -B -ntp clean package` passes all five modules (Inventory HTTP/unit, Notification unit/API/PostgreSQL, migration integration), zero failures/errors/skips. SAM template parses as YAML; SAM CLI and cfn-lint are not installed, so semantic SAM validation/local Lambda smoke remains outstanding. `git diff --check` passes.
- Fixes during verification: corrected active-user field/role columns after database migration caught incorrect assumptions; explicitly typed a nullable PostgreSQL JSON value; repaired parameter binding in the recipient assertion. Re-ran affected integration and full reactor successfully.
- Remaining beyond this slice: API Gateway/SAM not deployed; CloudFront/S3 integration, frontend end-to-end against local Lambda, dashboard/reports, user administration, local all-in-one launch, and Kubernetes/CI/CD remain roadmap work; full application still is not running/deployed.


### 2026-11-26 — Codex — CloudFront/S3 frontend hosting slice claim
- Task: add production hosting infrastructure for the existing React SPA and route inventory and notification APIs to distinct origins without changing the UI design.
- Branch/base: `feat/cloudfront-static-hosting` from local `main` after notification merge `e5f06af`; local-only commit/merge, no push.
- Owned paths: CloudFormation template, deploy/run documentation, frontend build/API routing verification, and this log.
- Acceptance: private S3 origin via CloudFront OAC; SPA route fallback; `/api/v1/*` routes to configured Inventory HTTPS origin; `/api/notifications*` routes to configured API Gateway HTTPS origin; forward Authorization, X-Branch-Id, query/body headers; disable API caching; validate template structure and run frontend tests/build.
- Research: official AWS CloudFront OAC, behaviors, S3 private origin and SPA error response docs before template finalization.
- Implemented: private encrypted/versioned S3 bucket, OAC bucket access policy, CloudFront distribution, per-behavior SPA route rewrite, cache-disabled API origins for Inventory and API Gateway, and deployment instructions explaining Vite local proxy vs production CloudFront. Updated deployment source diagram and README status.
- Verification: frontend `npm test` — PASS (3 tests); `npm run build` — PASS (2164 modules; existing third-party Rolldown `use client` warnings only). CloudFront template parses as YAML; `git diff --check` passes. AWS SAM/CloudFormation semantic validation is not available locally (SAM CLI/cfn-lint absent), no cloud deployment was attempted.
- Next: validate AWS templates when tooling/credentials are available; continue roadmap with reporting and administrative users, then a local all-in-one runtime and deployable CI/CD/Kubernetes work. App is still not deployed or running as a unified stack.


### 2026-11-26 — Codex — reports and dashboard slice claim
- Task: replace current dashboard/report placeholders with branch-aware live inventory summaries and operational reports using authoritative catalogue, branch_inventory, and stock_movements data.
- Branch/base: `feat/inventory-reports-dashboard` from local `main` after hosting merge `e2e07a8`; local-only commit/merge, no push.
- Owned paths: Inventory reporting/dashboard API and tests, React dashboard/report data wiring, contract docs, and this log.
- Acceptance: branch access enforced for staff/managers; admins may select a branch or view global totals; real valuation by category, movement trend, low-stock reorder quantities, and dead stock based on actual movement dates; no inferred sales or fabricated lead-time metrics; UI keeps the Stitch layout vocabulary and displays loading/error/empty states.
- Research: Spring MVC/JdbcTemplate and PostgreSQL aggregate documentation; inspect Stitch reports HTML and existing React/API contracts before implementation.
- Planned verification: rules unit tests, PostgreSQL HTTP integration for branch isolation/roles/calculations/date bounds, frontend tests/build, full Maven reactor.
- Stitch analysis: report mock includes portfolio value, inbound/outbound chart, category valuation, replenishment, and dead stock; invented sales velocity, dynamic lead-time, revenue risk, and turnover cannot be supported by current schemas, so omit those values rather than fabricate them. Keep the existing Inter/blue responsive panel/table system.
- Research consulted: Spring JDBC parameter binding and PostgreSQL aggregate function documentation; report layout and export options from Stitch `reports_apex_inventory/code.html`; frontend router/API and existing branch selector.
- Implemented: `/dashboard/summary` and manager/admin `/reports`; active catalogue/branch inventory counts, valuation by category, quantity movement trends, low/out replenishment with target quantity, dead stock by actual movement dates, selected-branch authorization and admin global scope. React dashboard now renders replenishment and recent movements. Reports include selectable periods, category valuation, urgency/dead-stock tables, CSV data export, and print-to-PDF. UI status behavior for API errors no longer claims endpoints are unimplemented.
- Verification: Inventory unit/HTTP+PostgreSQL integration and report service rule tests pass; integration verifies branch isolation, staff denial, admin global view, valuation arithmetic, stock movement quantity, and reorder calculation. Full `\\.\\mvnw.cmd -B -ntp clean package` — PASS: 64 tests across all five modules, zero failures/errors/skips. Frontend `npm test` — PASS (4 tests), including report render and selected-branch header. `npm run build` — PASS (2164 modules); third-party React Router/Lucide `use client` warnings only. `git diff --check` passes.
- Notes: the first dashboard assertion assumed a pristine integration DB; suite reuses a DB across test methods, so it now checks a nonzero product total. Frontend initially expected a weekly chart while the new date selector defaults to daily for 30 days; assertion was updated and rerun. Full application is still not deployed or running as one stack.


### 2026-11-26 — Codex — administrative user management slice claim
- Task: implement the existing User Management screen's supported workflows using documented role and branch IDs.
- Branch/base: `feat/administrative-user-management` from local `main` after report merge `c2ff1c8`; local-only commit/merge, no push.
- Owned paths: admin user API/repository/service/tests, React user management screen/tests, contract docs, and this log.
- Contract decisions from current UI/schema: supported identity fields are display name, corporate email, initial password, one of the three documented roles, active status, and branch assignments. Existing schema has no employee ID, 2FA, invitation token, or mail delivery, and architecture excludes email, so do not display mock-only capabilities or claim an invitation was sent. System administrators are globally scoped; staff/managers need active branch assignments.
- Security acceptance: all endpoints are system-admin only; passwords use existing `PasswordEncoder`; self-demotion/deactivation and disabling the final active administrator are prevented; branch assignments use existing membership validation; disabled accounts cannot log in.
- Verification plan: validation/service unit tests; HTTP/PostgreSQL integration for admin access, provisioning/login, role/assignment, edit/deactivation and last-admin guard; frontend tests/build; full Maven reactor.
- Research consulted: Spring Security password storage/DelegatingPasswordEncoder, method security, and existing UI form/schema/branch-assignment behavior.
- Implemented: admin-only account list/create/update APIs, documented role assignment and branch membership, password hashing, canonical field validation, disable/login denial, self-protection and final-admin guard. React page now lists/searches/filters accounts, provisions with branch assignments, edits role/branches/status, and states that email/2FA/invites are not supported. Added user API contract doc.
- Verification: user service unit tests and HTTP/PostgreSQL integration verify encoded initial password login, role and branch assignment, admin-only access, account deactivation/login denial, self-demotion block, concurrent last-admin protection, and manager/staff assignment rules. Full `\\.\\mvnw.cmd -B -ntp clean package` — PASS across five modules, zero failures/errors/skips (69 tests: database boundary 5, Inventory 50, Notification 7, migration integration 7). Frontend `npm test -- --run` — PASS (5 tests), including user provisioning request; `npm run build` — PASS (2164 modules; third-party React Router/Lucide `use client` warnings only). `git diff --check` passes.
- Fixes during verification: unit test initially evaluated its expected mock account before repository create; corrected to assert after the create call. Frontend accessible label includes helper text and test now selects by label prefix. Full gates reran successfully.

### 2026-11-26 22:58 UTC+2 — Antigravity — usability, logic fixes, walkthrough, Docker & E2E claim
- Task: fix user profile/password self-service, product `unitPrice` & branch `minimumQuantity` low-stock threshold editing, branch-aware `StockOperations` target branch & `OUT_OF_STOCK` visibility, add first-time user walkthrough, add Dockerfiles/Compose and run backend in Docker, run unit/integration/E2E tests, and publish bug & test report.
- Branch/base: `fix/usability-logic-docker-e2e` from local `main`; local-only commits/merge per owner direction, no push.
- Owned paths: `services/inventory-service/`, `services/notification-service/`, `frontend/`, `Dockerfile`s / `compose.yaml`, `docs/`, and `AI_COLLABORATION.md`.
- Acceptance: any authenticated user can view/edit profile & change password; managers/admins can set product unit price and branch low-stock threshold (`minimumQuantity`); stock operations show and select the target branch and clearly display `OUT_OF_STOCK` / `LOW_STOCK` / `IN_STOCK`; first-time user walkthrough works and is replayable; backend runs in Docker; unit, integration, and E2E tests pass; bug & test report documents Codex's prior tests and all new tests/fixes.

### 2026-11-26 23:25 UTC+2 — Antigravity — usability/logic fixes, walkthrough, Docker & E2E verified
- Task: fix user-reported usability/logic bugs, add first-time user walkthrough, containerize and run backend in Docker, run unit/integration/E2E tests, and publish bug & test report.
- Files/modules changed:
  - Backend: `AuthenticationController.java`, `InventoryAuthenticationService.java`, `InventoryUserRepository.java` (added `GET/PATCH /api/v1/auth/me` and `POST /api/v1/auth/change-password`); `CatalogueRequests.java`, `CatalogueRules.java`, `CatalogueService.java`, `CatalogueRepository.java` (added optional per-branch `minimumQuantity` on product create/update); `StockResult.java`, `StockService.java` (added `status` field); `CatalogueRulesTest.java`, `InventoryAuthenticationHttpIntegrationTest.java`.
  - Frontend: `api.js` (surface server `detail`/`message` errors, avoid login reload on `/auth/login` 401); `BranchSwitcher.jsx`, `Branches.jsx` (auto-select active branch, sync on `apex:branches-updated` and `apex:branch-changed`); `ProfilePage.jsx` (new `/profile` page for display name & password change); `WalkthroughModal.jsx` (first-time onboarding tour + replay via `?` Help); `App.jsx`, `styles.css`, `App.test.jsx`.
  - Docker & E2E & Report: `compose.yaml`, `services/inventory-service/Dockerfile`, `services/notification-service/Dockerfile`, `docker/notification-bridge/NotificationBridgeServer.java`, `docker/postgres/init-databases.sql`, `scripts/e2e-smoke.mjs`, `docs/BUG_AND_TEST_REPORT.md`.
- Unit & integration tests: `.\mvnw.cmd -B -ntp clean package` — PASS (exit 0, all 5 Maven modules including new unit and Testcontainers PostgreSQL HTTP integration tests).
- Frontend tests & build: `npm --prefix frontend test -- --run` — PASS (7/7 tests); `npm --prefix frontend run build` — PASS (2166 modules).
- Docker & live E2E test: `docker compose up -d --build` running (`apex-postgres`, `apex-inventory-service`, `apex-notification-service`) + Vite dev server (`http://localhost:5173`); `node scripts/e2e-smoke.mjs` — PASS (exit 0, 8/8 E2E stages including Outbox → Notification Lambda → `notification_db`).
- Claim released / handed to: ready for local commit and merge into `main`; live Docker backend + Vite frontend left running for user manual testing.

### 2026-11-27 15:59 UTC+2 — Antigravity — Free-Tier Terraform Infrastructure verified live
- Task: build minimal Free-Tier AWS Terraform infrastructure (`infra/terraform/`) for VPC, public/private/isolated subnets, Security Groups, Bastion EC2, K8s Master & Worker EC2s (`t3.micro`), RDS PostgreSQL 16 (`db.t3.micro`), and AWS Secrets Manager, using `depi-task` key pair in `eu-west-3`.
- Branch/base: `infra/free-tier-terraform-foundation` from `main`.
- Files created/modified:
  - `.gitignore` (ignore `.terraform/`, `*.tfstate*`, `*.tfplan`)
  - `infra/terraform/` (`versions.tf`, `providers.tf`, `variables.tf`, `main.tf`, `outputs.tf`, and modules `vpc`, `security_groups`, `bastion`, `ec2_k8s`, `rds`)
- Verification:
  - `terraform fmt -recursive` & `terraform validate` — PASS (`Success! The configuration is valid.`)
  - `terraform apply -auto-approve` — PASS (28 resources created in `eu-west-3`: VPC `vpc-0b01b4d32eafa968e`, Bastion `15.237.188.94`, K8s Master `10.0.10.214`, K8s Worker `10.0.10.26`, RDS PostgreSQL 16.15 `apex-inventory-dev-postgres.cfe2k86wicq6.eu-west-3.rds.amazonaws.com:5432`, Secrets Manager `apex-inventory/dev/rds-credentials`).
  - Live connectivity checks via `C:\Users\myfin\.ssh\depi-task.pem`:
    - Bastion -> K8s Master (`10.0.10.214`) SSH: PASS (`ip-10-0-10-214`)
    - Bastion -> K8s Worker (`10.0.10.26`) SSH: PASS (`ip-10-0-10-26`)
    - Bastion -> RDS (`10.0.40.208:5432`) `nc` + `psql` (`SELECT version(), current_database(), current_user;`) using Secrets Manager credentials: PASS (`PostgreSQL 16.15 | inventory_db | apex_admin`).
- Status: Live infrastructure left running for user manual testing before `terraform destroy`.

### 2026-11-27 19:16 UTC+2 — Antigravity — Single-database (`inventory_db`) + `notification` schema migration verified & pushed
- Task: consolidate `notification_db` into the single `inventory_db` database using a dedicated `notification` PostgreSQL schema owned by `notification_app` (ADR-010).
- Files modified:
  - `services/database-support`: `DatabaseTarget.java`, `DatabaseTargetTest.java` (`forNotifications` targets `inventory_db`).
  - `services/notification-service`: `NotificationDataSourceFactory.java` (`setCurrentSchema("notification")`), `V1__create_notification_schema.sql` (`notification.notifications`, `notification.processed_events`), `NotificationEventProcessor.java`, `NotificationApiHandler.java`, `NotificationDatabaseSettingsTest.java`, `NotificationEventProcessorIntegrationTest.java`.
  - `services/database-integration-tests`: `DatabaseMigrationTest.java` (verifies `public` vs `notification` schema isolation in `inventory_db`).
  - `docker/postgres/init-databases.sql`, `scripts/postgres/provision-databases.sql`, `compose.yaml`.
- Verification:
  - `.\mvnw.cmd -B -ntp clean package` — PASS (exit 0, all 5 Maven modules including PostgreSQL Testcontainers integration tests).
  - Live Docker Compose (`apex-postgres`, `apex-inventory-service`, `apex-notification-service`) + `node scripts/e2e-smoke.mjs` — PASS (exit 0, 8/8 E2E stages including Outbox -> Notification Lambda -> `notification.notifications` in `inventory_db`).
  - Terminated all containers and volumes via `docker compose down -v` (`docker ps` empty).
