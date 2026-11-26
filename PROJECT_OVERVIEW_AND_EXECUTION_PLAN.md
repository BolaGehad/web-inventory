# Apex Inventory — Project Overview & Execution Plan
**Document type:** Agent onboarding and implementation blueprint  
**Audience:** Antigravity, Gemini, other AI coding agents, human developers, and the project owner  
**Status:** Architecture baseline for repository reconnaissance; implementation facts must be verified in the actual repository.

---

## 1. Why this document exists

This document gives every developer and AI agent one coherent explanation of what Apex Inventory is, what is already decided, what must be built, how the existing frontend is to be connected, and in what order the work should happen.

It complements—not replaces—the detailed Mermaid and PlantUML diagrams, `DIAGRAM_GUIDE.md`, `AGENTS.md`, and the mandatory backend development skill.

**Important distinction:** Architecture diagrams describe the intended architecture. They do not prove that a component, endpoint, database migration, deployment, or test already exists. The first agent must inspect the real repository and record the verified current state.

## 2. Product summary

Apex Inventory is a restaurant inventory and branch management system intended to give an organization an accurate, auditable view of its shared product catalogue and stock at each branch. Authorized users should be able to manage branches, products and categories, record branch-level stock movements, monitor low/out-of-stock conditions, receive and manage in-app notifications, and review inventory reports.

The repository contains owner-supplied Stitch HTML/PNG screen exports and a design system, but it did not contain an executable React application. Build React from those references, preserve the visual system, and complete workflows to match the approved restaurant branch-inventory features. In production, CloudFront serves the React build from a private S3 origin and routes API paths to their respective backend boundaries.

The system is split into two business services: a long-running Java/Spring Boot Inventory Management Service and an AWS Lambda Notification Management Service. Each service owns its own PostgreSQL database. Inventory operations remain independent of notification delivery: stock changes and their outbox event are committed atomically, then notification processing occurs asynchronously and idempotently.

## 3. Main problem and intended users

### Problem being addressed

Inventory information can become unreliable when product records and stock changes are not consistently managed, audited, or surfaced to the people responsible for replenishment and operations. The system aims to centralize product and stock records, preserve movement history, make important stock conditions visible, and provide reporting for operational decisions.

### Application roles

These are the baseline application actors. The repository and installed UI must be inspected to confirm the exact role names and permissions before implementing authorization.

| Role | Expected responsibilities |
|---|---|
| Inventory Staff | View permitted inventory information; perform permitted stock-in, stock-out, and adjustment operations; review relevant in-app notifications. |
| Inventory Manager | Oversee products and stock, review low/out-of-stock conditions, manage or approve permitted operations, and access inventory reports. |
| System Administrator | Manage user access and roles, maintain system-level configuration, and perform authorized administrative operations. |

Business owners, developers, operators, and security reviewers are stakeholders, not automatically application login roles. Do not create application roles for them unless the actual requirements/UI establish that need.

## 4. Functional scope

The following capabilities define the intended scope. They are capability-level descriptions, not final API contracts. Exact behavior, fields, validation, and permissions must be reconciled with the existing frontend, requirements, and repository.

### 4.1 Identity and access
- Authenticate users through the Inventory Management Service.
- Manage users and role-based access control (RBAC).
- Issue, validate, and refresh/revoke tokens only as supported by the existing requirements and frontend.
- Enforce authorization on the server for every protected operation.

### 4.2 Product catalogue
- Manage branches and assign users to one or more permitted branches; system administrators can view/manage all branches.
- Create, view, update, and deactivate/manage products as the approved business rules require.
- Maintain branch-specific quantities and minimum thresholds for shared catalogue products.
- Manage product categories.
- Search, filter, and retrieve product details.
- Validate product identifiers and prevent invalid or duplicate catalogue data according to confirmed rules.

### 4.3 Stock operations and auditability
- Require an explicit authorized branch context for stock operations, movement history, and branch-filtered reports.
- Record stock-in operations.
- Record stock-out operations.
- Record authorized stock adjustments.
- Maintain stock quantity consistently.
- Record stock movement history with actor, timestamp, operation type, quantity delta, and relevant reference/reason fields as confirmed by the data model.
- Enforce stock rules, including prevention of invalid negative quantities unless an explicitly approved business rule permits them.
- Detect meaningful stock threshold transitions (for example, crossing to low stock, becoming out of stock, or recovery above a threshold).

### 4.4 In-app notifications
- Process inventory events asynchronously.
- Apply notification rules and prevent duplicate processing using an event identity/idempotency strategy.
- Create in-app notifications for the intended recipient(s).
- List notifications and retrieve unread counts.
- Mark a notification as read.
- Resolve/dismiss a notification as a separate state transition from marking it read.
- Support notification preferences only if confirmed in the existing requirements/UI.
- Do not implement email, SMS, mobile push, or other external notification delivery in this baseline.

### 4.5 Reporting
- Provide inventory reports required by the installed UI and confirmed project requirements.
- Apply role-based access to reports.
- Ensure report calculations are based on authoritative inventory data.
- Do not invent report metrics or filters; inspect frontend screens and existing requirements first.

## 5. Approved target architecture

### 5.1 Frontend and edge routing

- **React frontend:** Implement the application using the owner-supplied Stitch HTML screens as the visual and interaction reference. Preserve the established design system and improve incomplete or misleading workflows to match the approved product features.
- **AWS CloudFront + S3:** CloudFront serves the built React single-page application from a private S3 origin with SPA route fallback.
- CloudFront behavior `/api/v1/*` routes to the Inventory Management Service origin and forwards the Authorization header.
- CloudFront behavior `/api/notifications/*` routes to API Gateway, which invokes the Notification Management Lambda; this remains a distinct service boundary.
- Local development uses Vite and may proxy the two API prefixes to local endpoints. Nginx is not part of the approved production hosting path.
- Exact upstream addresses, headers, CORS behavior, authentication forwarding, and route rewrite behavior must be verified against the actual frontend and deployment environment.

### 5.2 Inventory Management Service

- **Technology:** Java + Spring Boot.
- **Runtime:** Long-running application deployed as a Kubernetes workload.
- **Owns:** Authentication, JWT/RBAC, user management, product catalogue, categories, stock operations, stock movement/audit history, inventory reporting, transactional outbox, and the outbox dispatcher.
- **Database:** `inventory_db`.
- **Branch scope:** branches are first-class inventory locations. Product/category catalogue records are shared; stock quantities and minimum thresholds are branch-specific. Staff and managers operate only in branches assigned to their users; system administrators have global scope. Stock movements and reports must include the branch context. Do not imply cross-branch transfer capability until its business rules are defined.
- Authentication is a module/capability inside this service. **Do not create a separate Authentication microservice.**

### 5.3 Notification Management Service

- **Technology/runtime:** AWS Lambda.
- **Exposure:** Synchronous notification REST APIs through API Gateway; asynchronous inventory-event processing from the Inventory service.
- **Owns:** Notification event processing, rules, idempotency, in-app notification creation, notification listing, unread counts, mark-read, resolve, and optional preferences if approved.
- **Database:** `notification_db`.
- This is a complete notification business capability, not merely a helper class inside the Inventory service.

### 5.4 Database ownership

There are two separate PostgreSQL databases:
- `inventory_db`, owned by Inventory Management Service.
- `notification_db`, owned by Notification Management Service.

They may initially be hosted on the same PostgreSQL server/instance, but they are not one database with two schemas. Each service must use separate credentials and access only its own database. Do not create cross-database foreign keys. References between service-owned records are logical identifiers carried in data/events.

Sharing a PostgreSQL server initially means the databases share an infrastructure failure domain. Do not describe this arrangement as database-level high availability or independent infrastructure isolation.

### 5.5 Inventory-to-notification event flow

The required consistency pattern is:

1. A user requests a stock operation.
2. Inventory service validates and authorizes the operation.
3. In one database transaction, it updates product quantity, inserts the stock movement/audit record, and inserts an outbox event if a meaningful notification transition occurred.
4. The transaction commits atomically.
5. An outbox dispatcher reads pending events and invokes the Notification Lambda asynchronously.
6. Lambda validates the event, applies notification rules, performs idempotency checks, and writes in-app notification records to `notification_db`.
7. Failures are retried/handled through the AWS Lambda asynchronous invocation failure configuration and the outbox dispatch policy. The exact retry, destination/DLQ, and reconciliation design must be confirmed during implementation and documented.
8. Notification failure must never roll back an already committed stock operation.

Generate events on meaningful state transitions, not every stock update. Examples include crossing from above minimum stock to at/below minimum, reaching zero stock, and recovering above the threshold. Confirm exact business rules with the UI/requirements.

### 5.6 Local development and production invocation

- Production Inventory-to-Lambda invocation uses the AWS SDK Lambda Invoke API asynchronously.
- Local development may use a local AWS SAM HTTP endpoint.
- Implement a small adapter/interface and configuration switch so local and production invocation mechanisms do not leak into business logic.
- Do not require production AWS credentials for ordinary unit/integration tests.

## 6. Explicit exclusions and constraints

Unless the project owner approves a documented architecture change, do not add:
- A separate Authentication microservice.
- Kafka, RabbitMQ, or any other message broker.
- Email, SMS, or push notification delivery.
- AI/ML functionality.
- An unrelated visual redesign that discards the approved Stitch design system.
- Direct access by one service to the other service's database.

Do not assume:
- The production Kubernetes provider (EKS, K3s, or another provider).
- A final high-availability topology or multi-region disaster-recovery design.
- Exact API paths beyond the documented route prefixes.
- Exact database columns, indexes, or constraints without inspecting the existing repository/UI and confirming the data model.
- That diagrams have been renderer-validated or that code has been implemented.

## 7. End-to-end user journeys to implement and verify

### Journey A — Sign in and access
1. User opens the React application.
2. CloudFront serves the SPA from a private S3 origin.
3. User submits credentials.
4. React calls the Inventory API through `/api/v1/`.
5. Inventory service authenticates the user and returns the agreed session/token response.
6. React uses the authenticated session for authorized requests.
7. Inventory service enforces role permissions on every protected endpoint.

### Journey B — Product/category management
1. Authorized user opens the catalogue.
2. React retrieves products/categories from the Inventory API.
3. User creates or edits a product/category.
4. Inventory service validates permissions and business rules.
5. Inventory service persists the change in `inventory_db`.
6. React receives the agreed response and refreshes the affected view.

### Journey C — Stock-in, stock-out, or adjustment
1. Authorized user submits a stock operation.
2. Inventory service validates the request and current stock rules.
3. A single transaction updates product quantity, inserts stock movement history, and inserts a threshold-transition outbox event when applicable.
4. The operation returns based on the inventory transaction result—not on notification delivery.
5. Dispatcher asynchronously delivers pending outbox events to Lambda.
6. Notification processing is idempotent and creates the appropriate in-app notification.

### Journey D — Notification center
1. React requests notifications through `/api/notifications/`.
2. CloudFront routes the request to API Gateway.
3. API Gateway/Lambda validates the caller identity according to the agreed secure integration contract.
4. Lambda reads notification data from `notification_db`.
5. User can mark a notification read.
6. User can separately resolve/dismiss it.
7. Duplicate event deliveries must not create duplicate logical notifications.

### Journey E — Inventory reporting
1. Authorized manager requests a report through `/api/v1/`.
2. Inventory service checks role permissions and validated filters.
3. It queries authoritative inventory data.
4. It returns the report in the response contract required by the existing UI.

## 8. Implementation roadmap

The first agent must perform reconnaissance and report findings before coding. After the owner approves the plan, implement small vertical slices in dependency order:

| Order | Slice | Main outcome | Required verification |
|---:|---|---|---|
| 0 | Repository reconnaissance | Verified frontend/API contracts, backend state, toolchain versions, Git state, existing tests, architecture discrepancies | Baseline builds/tests; diagram rendering checks; report verified facts and blockers |
| 1 | Database foundation | Separate database configuration/credentials, migrations, ownership boundaries | Migration tests against PostgreSQL; repository/persistence integration tests |
| 2 | Authentication and RBAC | Inventory-owned login/session/token and server-side authorization | Unit tests for auth rules; HTTP/security integration tests |
| 3 | Branch management and assignment | Branch CRUD, user-to-branch assignments, scoped access policy | Unit tests; HTTP/PostgreSQL integration tests for branch isolation and global administration |
| 4 | Product/category APIs | Shared catalogue operations plus branch inventory view matching React contracts | Service unit tests; API + PostgreSQL integration tests |
| 5 | Stock operations and movement history | Branch-scoped stock-in/out/adjustment behavior and audit trail | Business-rule tests; transaction, rollback, cross-branch denial, and concurrency integration tests |
| 6 | Transactional outbox and dispatcher | Atomic outbox creation and reliable dispatch | Atomicity tests; dispatcher retry/claim tests; adapter contract tests |
| 7 | Notification Lambda and APIs | Idempotent event handling and in-app notification endpoints | Handler/rule/idempotency unit tests; Lambda/API/DB integration tests |
| 8 | CloudFront/S3 and frontend integration | React UI connected to both backend boundaries and branch context | CloudFront behavior/policy validation; S3 SPA fallback, route/API contract smoke tests |
| 9 | Reporting | Required branch-filtered inventory reports | Calculation/permission unit tests; DB/API integration tests |
| 10 | Kubernetes deployment | Deployable manifests and verified runtime behavior | Manifest validation; local cluster deployment and smoke tests |
| 11 | CI/CD and infrastructure | Reproducible build/test/image/deployment workflow | Pipeline checks; safe environment deployment verification |

This order may be adjusted only when repository dependencies or owner-approved decisions justify it. Record the reason in `AI_COLLABORATION.md`.

## 9. Mandatory quality and development process

For every independently testable implementation slice, every agent must follow:

**Read → Analyze → Research → Plan → Implement → Unit Test → Integration Test → Fix → Re-run → Commit/PR → Handoff.**

- Read the architecture, skill, collaboration log, and affected diagrams.
- Inspect actual code and frontend contracts before choosing endpoints or schemas.
- Research official, version-matched documentation and maintained engineering practices.
- Write acceptance criteria and test plan before implementation.
- Implement one coherent slice.
- Add meaningful unit tests for business rules and failure cases.
- Add integration tests for every affected real boundary: HTTP/security, PostgreSQL, Lambda adapter/handler, API Gateway contract, CloudFront/S3 routing, etc.
- If a required check fails, stop, diagnose, fix, and rerun. Do not proceed to the next slice with a red check.
- If a test cannot run because a dependency/environment is unavailable, mark it `BLOCKED`, state the exact command and reason, and do not call it passed.
- Do not weaken tests, hide failures, or remove meaningful assertions to obtain a green build.
- Keep the shared `AI_COLLABORATION.md` updated with task ownership, branch, commits, files changed, test evidence, decisions, blockers, and next action.

## 10. Git and multi-agent operating model

- Use the mandatory feature-branch workflow in `.agent/skills/backend-development-lifecycle/SKILL.md`.
- Each contributor works on a dedicated short-lived branch created from the latest integration branch.
- Never commit directly to `main`; never force-push, rewrite shared history, or discard another agent's changes.
- Use Conventional Commits and focused commits.
- Open/prepare a pull request; merge only after required checks and authorized approval.
- Antigravity should act as the coordinating Integration Maintainer only if the project owner assigns that role. Other agents are Contributors.
- Parallel agents should use separate worktrees/isolated checkouts and claim non-overlapping file ownership.
- Coordinate shared-file updates. Use separate handoff notes when concurrent updates would conflict; the Integration Maintainer consolidates them.
- `AI_COLLABORATION.md` is the shared project memory. Private chat history is not a substitute.

## 11. Completion criteria

A feature slice is complete only when:
- Acceptance criteria are met.
- Unit tests pass.
- Relevant integration tests pass.
- Build, lint, static, and configuration checks relevant to the change pass.
- API contracts and frontend behavior remain compatible or approved changes are documented.
- Security and authorization behavior is verified.
- No secrets or unrelated files are committed.
- Changes are committed on the correct branch and pushed/PR-prepared.
- The collaboration file records actual evidence and a clear handoff.

The overall project is ready for owner review only when all approved scope is implemented, the end-to-end journeys work through CloudFront/S3 and the React UI, deployment procedures are repeatable, CI checks are green, and known limitations/open decisions are documented.

## 12. Open decisions — must not be invented by agents

Record and escalate these during reconnaissance:
- Exact repository root, current Git default branch, remote, and branch protection settings.
- Exact React routes, screens, API request/response shapes, token storage/refresh assumptions, and role labels.
- Existing backend code, build tool, Java/Spring Boot versions, and test conventions.
- Final PostgreSQL schemas, migration tool, connection strategy, and whether both databases are provisioned locally/production in the intended way.
- Exact API Gateway authorization and trusted identity propagation into Lambda.
- Lambda runtime, packaging, timeout, memory, reserved concurrency, retry policy, on-failure destination/DLQ, and IAM permissions.
- Outbox polling/claim strategy, retry/backoff, poison-event handling, retention, and reconciliation.
- Exact stock threshold rules, stock-negative policy, adjustment approval rules, and notification recipient selection.
- Exact report definitions and filters.
- Kubernetes provider, ingress/network topology, secrets management, and production deployment environment.
- CI/CD environments, release approvals, and rollback strategy.

## 13. Required first deliverable from Antigravity

Before implementing features, submit a reconnaissance report containing:
1. Repository tree and current Git status/remotes/branch.
2. Existing frontend screens/routes and a table of actual API calls/contracts.
3. Existing backend/service status and actual technology versions.
4. Database/migration status and ownership verification.
5. CloudFront/S3, API Gateway, Lambda, Kubernetes, Terraform/Ansible, and CI/CD status.
6. Mermaid/PlantUML validation results with renderer names/versions and exact failures.
7. Baseline test/build/lint results with exact commands and exit statuses.
8. A discrepancy list comparing code, frontend, diagrams, and requirements.
9. A prioritized implementation plan split into small testable slices.
10. Open decisions requiring project-owner approval.

**Stop after this report and wait for approval. Do not begin backend implementation until the project owner accepts the findings and plan.**
