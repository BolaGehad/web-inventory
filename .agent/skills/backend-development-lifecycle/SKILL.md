---
name: backend-development-lifecycle
description: Mandatory gated workflow for every backend change in Apex Inventory. Analyze the repository and architecture, research authoritative guidance, implement one small change, add unit and integration tests, run them, fix all failures, and only then proceed.
---

# Apex Inventory Backend Development Lifecycle

## Purpose and authority

This is a mandatory engineering workflow for every AI agent or developer implementing, modifying, debugging, or refactoring backend code in Apex Inventory. Follow it for every independently testable backend task, not only large features.

The project architecture and constraints in `DIAGRAM_GUIDE.md` and the diagram sources are authoritative unless the human project owner explicitly approves a documented change. `AGENTS.md` points here. `AI_COLLABORATION.md` is the shared source of truth for cross-agent handoffs.

**Non-negotiable gate:** Do not begin the next implementation slice while the current slice has failing, skipped-without-justification, or unexecuted required unit/integration tests. Diagnose, fix, and rerun. Never hide a failure, weaken an assertion, delete a meaningful test, or report an unrun test as passed merely to move forward.


## Git governance and branch discipline — mandatory for every agent

Git is the project-wide source of truth for code, diagrams, infrastructure, tests, and documentation. **No agent may treat a local uncommitted workspace as a completed handoff.** Every meaningful change must be isolated, reviewed, committed, and traceable.

### Branching model

Use a lightweight **feature-branch workflow** with `main` as the only assumed long-lived integration branch. Do not introduce `develop`, release branches, GitFlow, or another permanent branch unless the project owner explicitly chooses it. Each independent task or coherent implementation slice gets its own short-lived branch created from the latest integration branch available. For this project, the owner has directed local-only development: use local `main` as the base, commit the feature branch, then merge locally after verification. Do not push or open a remote PR unless the owner changes this direction.

Branch names MUST use:

`<type>/<short-kebab-case-description>`

Allowed types:
- `feat/` — new capability
- `fix/` — defect correction
- `refactor/` — behavior-preserving restructuring
- `test/` — test-only change
- `docs/` — documentation/diagram change
- `chore/` — tooling, dependency, or repository maintenance
- `infra/` — infrastructure/deployment change

Examples: `feat/inventory-stock-adjustment`, `fix/outbox-retry-state`, `test/notification-idempotency`, `docs/api-contracts`, `infra/nginx-routing`.

Do not put an agent's name alone in a branch name. Include the work item or behavior so humans and other agents can understand its purpose.

### Required Git role model

These are workflow responsibilities, not assumptions about GitHub account permissions:

1. **Contributor Agent** — owns one assigned task/branch; inspects the diff; adds tests; commits and pushes only its own branch; opens or prepares a pull request; never merges to `main` unless explicitly authorized by the owner.
2. **Integration Maintainer / Git Steward** — coordinates branch ownership, reviews changes, resolves integration conflicts without discarding work, checks CI and test evidence, updates the shared collaboration record, and merges approved pull requests when authorized. Prefer a human owner or a designated coordinating agent for this role.
3. **Project Owner** — approves architecture/API/schema changes, exceptions to quality gates, protected-branch policy, releases, production deployment, and any direct-to-main exception.

An agent MUST NOT assume it has authority to change repository settings, bypass branch protection, approve its own pull request, or merge code. If it lacks permission, it must prepare the branch and a complete handoff for the authorized maintainer.

### Start-of-task Git procedure

Before editing:

1. Run `git status --short --branch` and inspect `git branch --show-current`.
2. Inspect `git remote -v`, `git log -5 --oneline --decorate`, and `git diff` / `git diff --staged` to understand repository state.
3. If the worktree contains uncommitted changes not created by you, STOP. Do not reset, clean, stash, overwrite, or commit another agent's work. Record the state in `AI_COLLABORATION.md` and coordinate with the owner.
4. Fetch the latest remote refs: `git fetch origin`.
5. Update local `main` safely: `git switch main` then `git pull --ff-only origin main`. If this fails or local `main` has unique commits, STOP and investigate; do not force-reset it.
6. Create a task branch: `git switch -c <type>/<description>`.
7. Record branch name, base commit, task scope, owned paths, and agent identity in `AI_COLLABORATION.md` before implementation.

If the repository does not use `main`, inspect its configured default branch and ask/record the actual integration branch; do not create a competing default branch.

### Parallel-agent isolation and shared-file safety

- Each concurrently working agent MUST use a separate branch and a separate worktree or isolated checkout where available. Never have multiple agents independently edit the same working directory/branch at the same time.
- Claim file/module ownership in `AI_COLLABORATION.md` before editing. Avoid overlapping ownership; coordinate explicitly before touching another agent's files.
- Treat `AI_COLLABORATION.md` as a shared coordination artifact. Do not overwrite its existing content or another agent's claims. Append a uniquely timestamped handoff and preserve history.
- To avoid concurrent write conflicts, only one agent at a time may edit the shared collaboration file in a given shared worktree. If several agents need to report simultaneously, each must create a separate handoff note under `agent-handoffs/` on its own branch; the Integration Maintainer then merges those notes into `AI_COLLABORATION.md` and preserves their contents. If that folder does not exist, create it with the first handoff.
- Never use `git add .` blindly. Stage only files owned by the task and inspect `git diff --staged` before committing.

### Commit rules

Use the Conventional Commits format:

`<type>(<optional-scope>): <imperative concise description>`

Examples:
- `feat(inventory): add stock adjustment endpoint`
- `fix(outbox): prevent duplicate dispatch claims`
- `test(notification): cover duplicate event delivery`
- `docs(architecture): clarify notification API boundary`
- `refactor(auth): extract token validation policy`
- `chore(build): pin testcontainers version`

Allowed common types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`. Use `!` and a `BREAKING CHANGE:` footer for breaking changes. Keep commits focused and atomic: one logical change per commit, including its relevant tests. Do not bundle unrelated formatting, generated output, or another agent's work.

Before every commit:
- `git status --short`
- run relevant tests and quality gates from this skill;
- `git diff --check`;
- inspect `git diff --staged` and confirm no secrets, credentials, local files, build outputs, or unrelated changes;
- update the shared handoff with actual test evidence.

### Local-only integration workflow

The project owner has authorized local commits and local feature-branch merges while working alone. Complete tests and diff review on the feature branch, update `AI_COLLABORATION.md`, commit, then merge to local `main` with a merge commit. Do not push, create a PR, or publish artifacts unless the owner asks.

### Push and pull-request rules

1. Remote collaboration is disabled by owner direction for now. If that changes, push only the task branch: `git push -u origin <branch-name>`.
2. Open a pull request from the task branch into the repository's integration branch (normally `main`). If the agent cannot create a PR, provide the exact title, base/head branches, summary, test evidence, risks, and checklist for the authorized user/maintainer.
3. PR title SHOULD follow Conventional Commits, e.g. `feat(inventory): add stock adjustment endpoint`.
4. The PR description MUST state purpose, scope, architecture/API/DB/event impact, migrations, test commands and results, known limitations, and rollback considerations.
5. Do not mark the PR ready while required tests are failing, unexecuted, or blocked. A blocked check must be disclosed and approved explicitly; it is not a pass.
6. Resolve review comments and rerun affected tests. Keep the PR focused and reasonably small.
7. Merge only after required CI checks pass, review requirements are satisfied, conflicts are resolved, and the authorized maintainer approves. Delete the short-lived branch after successful merge when repository policy allows.

### Protected `main` policy

The repository owner / Git Steward SHOULD configure GitHub branch protection or a ruleset for `main`, where available:
- require pull requests (no direct pushes by contributors/agents);
- require the relevant CI status checks (build, unit tests, integration tests, lint/static checks);
- require review approval from an authorized reviewer (at least one for a small team, if supported);
- require conversation resolution;
- disallow force pushes and branch deletion;
- restrict bypass permissions to the project owner/administrators;
- consider requiring linear history if compatible with the team's chosen merge strategy.

If the GitHub plan or repository permissions do not support a setting, record the limitation and enforce the same rule procedurally. Do not claim branch protection is enabled unless it has been verified in repository settings.

### Conflict and recovery rules

- If `git status` reveals unexpected changes, STOP and ask/coordinate; never discard them.
- Do not use `git reset --hard`, `git clean -fd`, `git push --force`, or `git push --force-with-lease` as routine cleanup. These commands can destroy or rewrite other work and are prohibited unless the project owner explicitly authorizes a specific recovery plan.
- Do not rebase, amend, or rewrite commits on a branch another agent is using or that has been shared for review. Coordinate with the branch owner first.
- When syncing a task branch, fetch and integrate the latest target branch using the repository's agreed merge/rebase policy. Resolve conflicts deliberately, inspect the full result, and rerun all affected tests.
- Never resolve a conflict by blindly choosing `ours` or `theirs`. Understand both changes and preserve required behavior. Record non-trivial conflict decisions in `AI_COLLABORATION.md`.
- Never commit generated secrets, `.env` files, credentials, local database dumps, build artifacts, or IDE-specific noise. Follow the repository `.gitignore`; add safe ignore rules when needed.

### Git completion checklist

A task is not handed off until all applicable items are true:
- [ ] Work is on the assigned task branch, not `main`.
- [ ] Only task-owned files are staged and committed.
- [ ] Commits follow Conventional Commits and represent coherent changes.
- [ ] Unit and integration gates in this skill have passed, or blockers are explicitly marked `BLOCKED` and escalated.
- [ ] `git diff --check` passes and the final diff has been reviewed.
- [ ] The branch is pushed and a PR is opened/prepared, or the owner-approved local-only workflow is recorded.
- [ ] `AI_COLLABORATION.md` records branch, commits, PR link/ID if available, files changed, test evidence, blockers, and next action.
- [ ] The task claim is released or explicitly handed to the next agent.

**No uncommitted local-only work may be reported as completed. No agent may bypass this Git workflow to save time.**

## Required lifecycle (repeat for every slice)

### 0. Synchronize with other agents

1. Read `AGENTS.md`, this skill, `DIAGRAM_GUIDE.md`, and the relevant Mermaid/PlantUML sources.
2. Read `AI_COLLABORATION.md` before touching code.
3. Check the latest status, active work, decisions, blockers, and files owned by other agents.
4. Claim a narrowly scoped task in the shared file before editing. Avoid concurrent edits to the same files. If another agent owns the area, coordinate first.
5. Reconcile the current repository state with the handoff; do not assume another agent's reported work is present until inspected.

### 1. Analyze before coding

1. Inspect the actual repository: directory structure, build files, framework versions, configuration, migrations, existing tests, API contracts, frontend calls, CloudFront/S3 routing configuration, and deployment manifests relevant to the task.
2. Trace the requested behavior end-to-end. Identify caller, controller/handler, service, persistence, external adapter, response/event, and failure paths.
3. Compare the implementation plan against the architecture diagrams. Record any discrepancy; do not silently change service boundaries, actors, endpoint prefixes, data ownership, database ownership, or event semantics.
4. Identify acceptance criteria, validation rules, authorization requirements, transaction boundaries, idempotency requirements, observability, and backward compatibility.
5. Establish a baseline: run the existing relevant build/tests before changing code where feasible. Record pre-existing failures separately in `AI_COLLABORATION.md`.
6. Split work into small, reviewable vertical slices. Each slice should deliver one coherent behavior with its tests.

### 2. Research authoritative implementation guidance

Before choosing a non-obvious implementation, research current, version-matched, authoritative material:
- Official documentation for the actual Java, Spring Boot, Spring Security, AWS SDK, AWS Lambda, PostgreSQL, Kubernetes, Nginx, or other technology/version in use.
- Official project documentation and migration/release notes for APIs that may have changed.
- Established engineering guidance for testing, security, reliability, and maintainability.

Prefer official docs and maintained primary repositories over blogs, copied snippets, or generated answers. Verify versions against the repository's build files. Do not paste code blindly: understand it, adapt it to existing conventions, and cite useful references in the handoff when the decision is consequential. If web access is unavailable, state that limitation and use installed project documentation or existing repository patterns; do not pretend research occurred.

### 3. Design the slice

Before implementation, write a short plan in the task/PR description or shared handoff:
- behavior and acceptance criteria;
- files/modules expected to change;
- API/data/event contract impact;
- unit tests to add/update;
- integration tests to add/update;
- security and failure cases;
- exact verification commands.

Keep business logic out of controllers and infrastructure adapters where the existing architecture supports layered separation. Prefer explicit interfaces at external boundaries, dependency injection, cohesive modules, clear names, small methods, and simple designs. Avoid speculative abstractions, duplicated logic, unnecessary dependencies, and unrelated refactoring.

### 4. Implement one slice only

1. Implement the smallest coherent change that satisfies the acceptance criteria.
2. Add or update tests in the same change.
3. Preserve API compatibility unless a documented, approved contract change is required.
4. Validate inputs at trust boundaries; enforce authorization server-side; never trust browser-supplied user identity or role claims.
5. Keep secrets out of source code, logs, tests, and shared handoff files.
6. Use database migrations for schema changes. Do not manually mutate a shared or production database to make tests pass.
7. Respect service data ownership: Inventory service accesses `inventory_db`; Notification service accesses `notification_db`. No cross-database foreign keys or direct cross-service database access.
8. Keep inventory stock update, stock movement, and outbox event atomic. Notification delivery failure must not roll back a committed inventory transaction.
9. Preserve idempotency and retry semantics for asynchronous notification processing.
10. Do not add a message broker, external email/SMS/push delivery, AI capability, or a separate authentication microservice unless the owner explicitly approves an architecture change.

### 5. Unit testing — mandatory

Write meaningful unit tests for changed business logic and edge cases. Use the test framework already adopted by the repository.

For Spring Boot/Java code, typically use JUnit 5 and the project's existing mocking/assertion libraries. Unit tests should isolate the unit and verify behavior, not merely line execution.

At minimum, cover where applicable:
- normal success path;
- boundary values and validation failures;
- missing/invalid input;
- authorization decisions at the appropriate layer;
- business-rule branches;
- not-found and conflict cases;
- exception/error mapping;
- idempotent duplicate handling;
- retryable versus non-retryable failures;
- transaction/outbox decision logic;
- regression for the reported defect.

Do not mock the very behavior the test claims to verify. Assertions must fail if the behavior is broken. Keep tests deterministic and independent of external networks, clocks, random values, and shared mutable state; inject or control these dependencies.

### 6. Integration testing — mandatory

Every backend slice that crosses a real boundary must have integration tests for the affected boundary. Do not treat unit tests or mocked controller tests as a substitute.

Select the appropriate integration scope:
- **Spring Boot HTTP/API:** boot the application or focused Spring test context; exercise real routing, validation, serialization, exception handling, security filters, and persistence as appropriate.
- **PostgreSQL persistence:** use a disposable PostgreSQL instance, preferably Testcontainers if Docker is available. Run the real migrations and verify repository queries, constraints, transaction rollback/commit, and data isolation.
- **Inventory transaction/outbox:** verify product quantity, stock movement, and outbox record commit atomically; verify rollback leaves none of the partial writes.
- **Lambda notification processing:** test handler/event contract, idempotency, malformed events, retry behavior, and persistence. Use the repository's SAM/local adapter or AWS-supported test approach where appropriate; do not require production AWS credentials for ordinary tests.
- **Inventory-to-Lambda adapter:** verify async invocation payload, event identity, error handling, and configuration switching using a controlled local/test adapter or SDK stub. Also run a local SAM integration where the project setup supports it.
- **Notification API Gateway boundary:** verify route mapping, JWT validation/identity propagation, request/response contracts, and that recipient identity comes from trusted claims rather than a browser-supplied ID.
- **CloudFront/S3 + React + backend integration:** verify `/` serves the SPA and client routes fall back correctly; `/api/v1/` reaches Inventory; `/api/notifications/` reaches API Gateway; origin access, headers, CORS, auth forwarding, and error behavior match the documented contract. For local dev, verify the Vite proxy paths.
- **Cross-service flow:** test a stock threshold transition through outbox dispatch to in-app notification, including duplicate delivery and downstream failure. No broker is involved.

Use real infrastructure dependencies when compatibility is the thing being tested (e.g., PostgreSQL); use fakes/stubs at true external boundaries when a real AWS environment would be costly or unsafe. Never let tests write to production resources.

### 7. Run quality gates and inspect results

Run, in order, the narrowest fast checks and then the broader checks:
1. formatter/linter/static analysis configured by the repo;
2. unit tests for the changed module;
3. integration tests for changed boundaries;
4. complete backend test suite;
5. package/build;
6. relevant contract/config checks (migrations, OpenAPI, Lambda packaging, CloudFront/S3 configuration, Kubernetes manifests);
7. frontend/API contract checks if the change affects the integration surface.

Use the exact commands discovered from the repository (Maven/Gradle/npm/etc.). Do not invent commands or claim they ran if they did not. Capture exit codes and useful failure output.

### 8. Failure gate — fix before proceeding

If any required test, build, migration validation, or configuration check fails:
1. STOP. Do not implement the next feature/slice.
2. Classify the failure: regression from this change, pre-existing failure, flaky/environmental failure, test defect, dependency/service outage, or architecture/contract mismatch.
3. Reproduce the failure and identify the root cause. Do not simply rerun until it passes.
4. Fix production code or test setup as appropriate. Never weaken or remove a valid test to obtain a green build.
5. Rerun the failed test, then the full relevant unit and integration suites, then the broader gates.
6. Repeat until all required checks pass.
7. If blocked by unavailable infrastructure or a genuine pre-existing issue, do not proceed as if validated. Document the exact blocker, attempted commands, logs (with secrets redacted), impact, and the explicit approval needed to defer it. The owner decides whether to accept a documented exception.

A test may be marked not applicable only with a clear technical reason in the handoff. A required test that cannot run is **BLOCKED**, not **PASSED**.

### 9. Review and close the slice

Before calling a slice complete:
- inspect the final diff for unrelated changes, secrets, debug code, TODOs, dead code, and accidental generated files;
- check API/DB/event compatibility and authorization;
- confirm tests are meaningful and include failure cases;
- ensure documentation and diagrams are updated if contracts or architecture changed;
- provide a concise summary, changed files, exact commands, pass/fail counts, and remaining risks;
- update `AI_COLLABORATION.md` with status, decisions, test evidence, and next step;
- release the task ownership/claim.

Only then start the next slice.

## Apex Inventory-specific acceptance checks

For any change touching these flows, add the relevant checks:

### Authentication and authorization
- Passwords are never stored or logged in plaintext.
- JWT signature, expiry, issuer/audience (when configured), and role/permission checks are validated.
- Unauthorized users cannot access protected APIs.
- Notification recipient identity is derived from validated token claims, not a request-body recipient ID.
- User/role administration is restricted to authorized administrators.

### Stock and audit integrity
- Stock-in, stock-out, and adjustment enforce domain rules and prevent invalid negative stock unless an approved business rule says otherwise.
- Product quantity, stock movement/audit record, and threshold-transition outbox event are transactionally consistent.
- Concurrent stock updates do not silently overwrite each other; use the repository's chosen locking/versioning strategy and test it.
- Low-stock/out-of-stock/recovery events occur on meaningful threshold transitions, not every stock update.

### Outbox and notifications
- Outbox dispatch is safe to retry and does not mark an event delivered before the invocation outcome is known according to the chosen protocol.
- Duplicate event delivery does not create duplicate in-app notifications.
- Notification failure does not undo inventory stock transactions.
- Mark-read and resolve are distinct states and operations.
- Notification list/unread count are scoped to the authenticated recipient.

### Data ownership and integration
- Inventory service uses only `inventory_db`; notification service uses only `notification_db`.
- Databases are separate PostgreSQL databases even if hosted on one server.
- No cross-database foreign keys or direct cross-service database reads.
- CloudFront route prefixes and API contracts match the diagram sources and actual frontend integration.
- Stitch design intent is preserved; workflow gaps may be completed to meet the product requirements confirmed by the owner.

## Definition of Done

A backend slice is DONE only when:
- [ ] Acceptance criteria are met.
- [ ] Implementation matches the approved architecture and repository conventions.
- [ ] Unit tests are added/updated and pass.
- [ ] Integration tests are added/updated for every affected boundary and pass.
- [ ] Relevant regression and failure-path tests pass.
- [ ] Build/lint/static/config checks pass.
- [ ] No secrets or unrelated changes are introduced.
- [ ] `AI_COLLABORATION.md` is updated with evidence.
- [ ] Any architecture/API/schema changes are documented and reflected in source diagrams.

**Never move to the next slice on a red or unverified gate.**


## Primary engineering references

Use these as starting points, then verify the documentation version matches the actual repository:

- Spring Boot testing reference: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
- Spring Boot Testcontainers support: https://docs.spring.io/spring-boot/reference/testing/testcontainers.html
- Testcontainers Java overview: https://java.testcontainers.org/
- Testcontainers Spring Boot REST API example: https://testcontainers.com/guides/testing-spring-boot-rest-api-using-testcontainers/
- Google Engineering Practices — what reviewers look for, including meaningful unit/integration tests: https://google.github.io/eng-practices/review/reviewer/looking-for.html
- Google Engineering Practices — small changes and keeping related tests in the same change: https://google.github.io/eng-practices/review/developer/small-cls.html

These are reference material, not a substitute for checking the current project's actual versions, dependencies, conventions, and test commands.


## Git workflow references

- GitHub Docs — protected branches and required reviews/status checks: https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches
- GitHub Docs — managing protected branches: https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches
- Atlassian — feature branch workflow: https://www.atlassian.com/git/tutorials/comparing-workflows/feature-branch-workflow
- Conventional Commits 1.0.0: https://www.conventionalcommits.org/en/v1.0.0/
- Google Engineering Practices — code review expectations and tests: https://google.github.io/eng-practices/review/reviewer/looking-for.html
- Google Engineering Practices — small, self-contained changes: https://google.github.io/eng-practices/review/developer/small-cls.html

Use these as workflow guidance; repository-specific branch protections, CI checks, merge strategy, and permissions must be inspected rather than assumed.
