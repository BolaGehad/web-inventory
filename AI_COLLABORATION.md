# Apex Inventory — Shared AI Collaboration & Handoff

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
- Frontend: existing React application; preserve the current UI and behavior unless the owner explicitly requests a change.
- Web server/reverse proxy: Nginx serves the React SPA and routes APIs.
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

- `AGENTS.md` — mandatory project-wide rules.
- `.agent/skills/backend-development-lifecycle/SKILL.md` — mandatory analyze/research/implement/unit-test/integration-test/fix gate.
- `DIAGRAM_GUIDE.md` — diagram reading order, catalogue, and consistency rules.
- `mermaid/` and `plantuml/` — editable architecture source.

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

## Current project status

**Overall status:** Repository reconnaissance is complete. Database foundation is implemented and merged locally. No changes have been pushed.

**Current active task:** No task is claimed by default. Claim below before beginning.

**Known verification status of diagram sources:** Mermaid CLI 12.2.0 rendered 34/35 sources; `12_sequence_stock_operation.mmd` fails to parse because of a semicolon in a message. PlantUML validation remains unavailable because no renderer or JAR is installed.

**Known open decisions / checks:**
- The repository contains static UI exports but no executable React source or UI/API calls to inspect.
- The repository now uses Java 21, Spring Boot 4.2.0 and the Maven Wrapper 3.10.2.
- Docker/Testcontainers is available; PostgreSQL 16.15 integration tests pass.
- Confirm SAM local setup and Lambda runtime/handler conventions.
- Confirm actual Nginx config and API Gateway route configuration.
- Production Kubernetes provider and production topology remain undecided.
- The owner-approved database baseline is implemented in the V1 migrations.

## Active task claims

| Agent | Task | Files/modules owned | Started (UTC) | Expected checks | Status |
|---|---|---|---|---|---|
| Codex | Database foundation: schema decisions, independent migrations and database configuration | `services/inventory-service`, `services/notification-service`, `AI_COLLABORATION.md` | 2026-11-26 16:50 UTC | Unit/config checks and migration integration tests against PostgreSQL | COMPLETE |

## Implementation board

| Slice | Scope | Status | Owner | Unit tests | Integration tests | Notes / next action |
|---|---|---|---|---|---|---|
| 0 | Repository reconnaissance and baseline test run | NOT VERIFIED | Unassigned | Not run/unknown | Not run/unknown | Inspect repository; record build commands, existing failures, frontend API contracts, Nginx, migrations |
| 1 | Database migrations, separate DBs and credentials | PASS | Codex | 11 passed | 5 passed on PostgreSQL 16.15 | Separate migrations and ownership checks verified against the owner's approved baseline |
| 2 | Inventory authentication, JWT and RBAC | NOT STARTED | Unassigned | Required | Required for HTTP/security behavior | Auth remains inside Inventory service |
| 3 | Product/category APIs | NOT STARTED | Unassigned | Required | Required for API + persistence | Match current React contract |
| 4 | Stock transaction, movement/audit and outbox | NOT STARTED | Unassigned | Required | Required transaction/rollback/concurrency tests | Atomic writes are mandatory |
| 5 | Outbox dispatcher and Lambda invocation adapter | NOT STARTED | Unassigned | Required | Required adapter/local invocation tests | Async; no broker |
| 6 | Notification Lambda processing and API | NOT STARTED | Unassigned | Required | Required persistence/idempotency/API tests | Owns notification_db |
| 7 | Nginx + React + backend integration | NOT STARTED | Unassigned | Required where logic exists | Required route/contract smoke tests | Preserve existing React UI |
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
| ADR-006 | Existing React frontend is preserved; Nginx serves SPA and proxies APIs | Backend integration must fit the installed UI | Accepted baseline |
| ADR-007 | Production Kubernetes provider is undecided | Avoids inventing cloud/infrastructure commitment | Open |

## Test evidence log

Record actual commands, environment, timestamps, exit codes, and concise output. Link to CI run/build artifacts where available. Never record secrets.

| Date/time (UTC) | Agent | Slice | Command | Result | Evidence / failure summary |
|---|---|---|---|---|---|
| 2026-11-26 17:17 UTC | Codex | Database foundation | `.\mvnw.cmd -B -ntp -pl services/database-support,services/inventory-service,services/notification-service -am test` (Windows PowerShell, Java 21.0.11, Maven Wrapper 3.10.2) | PASS (exit 0) | 11 tests: 5 database-support, 3 inventory configuration, 3 notification configuration; 0 failures/errors/skips. |
| 2026-11-26 17:26 UTC | Codex | Database foundation | `.\mvnw.cmd -B -ntp -pl services/database-integration-tests -am test` (Windows PowerShell, Java 21.0.11, Maven Wrapper 3.10.2, Docker Desktop 29.8.0, PostgreSQL 16.15 via `postgres:16-alpine`) | PASS (exit 0) | 5 integration tests passed; Flyway applied both V1 migrations; service database isolation, schema constraints, notification idempotency and lifecycle fields verified. |

## Handoff log (append-only)

### Initial package handoff
- **Status:** Architecture sources and agent instructions packaged.
- **Created:** `AGENTS.md`, `GEMINI.md`, `DIAGRAM_GUIDE.md`, `.agent/skills/backend-development-lifecycle/SKILL.md`.
- **Next agent must:** read all instructions; inspect actual repository; render/validate Mermaid and PlantUML sources; run baseline tests; update this file with verified facts before backend implementation.
- **Important:** No backend implementation or test pass is claimed by this package handoff.

### New entries
Append each handoff below using this template:

```text
### YYYY-MM-DD HH:MM UTC — <agent>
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

### 2026-11-26 16:48 UTC — Codex (repository bootstrap)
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

### 2026-11-26 16:50 UTC — Codex — task claim
- Task: Slice 1 — database foundation, limited to decisions supported by the supplied architecture and a pair of service-owned schemas.
- Branch/base: `feat/database-foundation` from local `main` at `d411359`; all work stays local; no push.
- Owned files/modules: `services/inventory-service/`, `services/notification-service/`, and this collaboration record.
- Acceptance criteria: separate `inventory_db` and `notification_db` migration/configuration boundaries; separate credentials supplied through environment/configuration; no cross-database foreign keys or service access; migrations are repeatable and validated against PostgreSQL.
- Tests planned: unit/config tests for ownership/configuration and integration tests applying each migration set to isolated PostgreSQL databases. Exact commands await official-version/toolchain research and Docker availability check.
- Open schema concern: source ERDs disagree on `username` versus `email`, optional product fields, and role names; avoid resolving these silently.
- Status: in progress; no implementation files edited yet.
### 2026-11-26 16:51 UTC — Codex — owner decision recorded
- Owner approved the proposed database baseline: email identity; roles; product unit price and decimal quantities; movement actor/type/before/after/reason/time; notification-owned tables with `(event_id, recipient_user_id)` idempotency; no cross-database foreign keys; preferences deferred until actual UI confirmation.
- Research-selected local toolchain: Java 21 (installed), Spring Boot 4.2.0, Maven Wrapper 3.10.2, PostgreSQL 19, Flyway 13.12.2, Testcontainers 2.0.5. Official documentation confirms Java 21 is supported by Boot 4.2 and Lambda; Boot 4.2 supports Maven 3.6.3+; Flyway SQL migrations and PostgreSQL plugin; Testcontainers PostgreSQL + JUnit 5 support.
- References: https://docs.spring.io/spring-boot/system-requirements.html ; https://docs.spring.io/spring-boot/4.2-SNAPSHOT/how-to/data-initialization.html ; https://maven.apache.org/download.cgi ; https://maven.apache.org/tools/wrapper/ ; https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database ; https://java.testcontainers.org/modules/databases/postgres/ ; https://java.testcontainers.org/test_framework_integration/junit_5/ ; https://www.postgresql.org/about/press/ .
- Docker Desktop 29.8.0 Linux engine is running for disposable PostgreSQL integration tests. No production credentials or databases will be used.

### 2026-11-26 17:27 UTC — Codex — database foundation complete
- Task: implement the first roadmap slice for separate Inventory and Notification PostgreSQL databases, ownership validation, and V1 schema migrations.
- Files/modules changed: Maven multi-module build and wrapper; `database-support`; `inventory-service`; `notification-service`; `database-integration-tests`; PostgreSQL provisioning SQL; environment example, Git ignore, README, database configuration guide, and this log.
- Repository facts inspected: repository has no React source; only static design exports are available. Inventory deployable app supplies a Spring Boot entry point and guarded Flyway configuration; Notification config is kept in its own module. No Nginx integration or API contract was added in this database slice.
- Architecture/API/schema decisions: followed the owner's approved baseline (email identity, roles, product price/decimal quantities, stock movement actor/type/before/after/reason/time; notification-owned tables with `(event_id, recipient_user_id)` idempotency; no cross-database foreign keys; defer notification preferences). Migration test uses PostgreSQL 16.15 (`postgres:16-alpine`), an already cached version supported by the Flyway configuration; an attempted PostgreSQL 18 image pull stalled, and PostgreSQL 19 produced a Flyway newer-than-verified warning despite passing.
- Unit tests: `.\mvnw.cmd -B -ntp -pl services/database-support,services/inventory-service,services/notification-service -am test` — PASS, exit 0, 11 tests.
- Integration tests: `.\mvnw.cmd -B -ntp -pl services/database-integration-tests -am test` — PASS, exit 0, all module unit suites plus 5 PostgreSQL 16.15 integration tests.
- Other checks: `git diff --check` — PASS (line-ending normalization warnings only). Docker Desktop 29.8.0. Tests use disposable Testcontainers and hard-coded fixture credentials only; no secrets or external DBs used.
- Failures and root causes: PostgreSQL driver was initially runtime-only though notification datasource factory compiles against `PGSimpleDataSource`; a datasource URL test asserted the unnormalized URL; PostgreSQL 18 image pull stalled.
- Fixes applied: made notification PostgreSQL driver a compile dependency; tested normalized datasource database name; used cached PostgreSQL 16.15 image after 18 stalled. Earlier pre-research trial on PostgreSQL 19 also passed 5/5 integration checks, but final repeatable test target is PostgreSQL 16.15.
- Remaining risks/blockers: no executable React frontend was present in the supplied repository; confirm/restore missing `DIAGRAM_GUIDE.md`; PlantUML renderer was unavailable during reconnaissance. API, authentication, Nginx, and frontend integration remain future roadmap slices and are intentionally untouched here.
- Next exact action: commit this feature branch locally and merge it locally into `main`; do not push. Next roadmap slice should inspect/settle the API/auth contract against the architecture and the actual frontend when available.
- Claim released / handed to: database foundation complete; no claim on the next slice.

### 2026-11-26 17:29 UTC — Codex — local merge complete
- Task: finish the owner-approved local-only Git workflow for the database foundation slice.
- Branch and commits: feature commit `7df053c` on `feat/database-foundation`; no-fast-forward merge commit `378828a` on local `main`, based on initial baseline commit `d411359`.
- Verification: unit and integration evidence is recorded above; no files changed during the merge.
- Remote: no push performed. The empty GitHub origin has no `main` branch; local `main` no longer tracks the missing `origin/main` ref.
- Next exact action: continue only with the next roadmap slice after checking the real frontend source/API contract when it becomes available; current checkout is local `main`.
- Claim released / handed to: Slice 1 merged locally; no active claim.
