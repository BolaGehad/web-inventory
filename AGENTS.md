# Apex Inventory — Mandatory Instructions for Every AI Agent

Read this file before inspecting, planning, or changing this repository.

## Required reading order

1. `AI_COLLABORATION.md` — shared status, ownership, decisions, blockers, and handoff log.
2. `DIAGRAM_GUIDE.md` — architecture baseline, diagram catalogue, reading order, and cross-diagram consistency rules.
3. `mermaid/` and `plantuml/` — source-of-truth architecture views. Read every diagram relevant to your task; read all diagrams before proposing an architecture change.
4. `.agent/skills/backend-development-lifecycle/SKILL.md` — mandatory gated development and testing lifecycle for all backend work.

## Mandatory behavior

- Do not start implementation until you have read the relevant architecture diagrams and shared handoff.
- Do not invent architecture, API routes, database fields, actors, infrastructure, or requirements. Inspect the actual repository and record unresolved decisions.
- Use the owner-supplied Stitch exports as the visual and interaction reference. Preserve their design system while completing workflows to match the approved restaurant branch-inventory features. Production CloudFront serves the React SPA from S3 and routes `/api/v1/*` to Inventory and `/api/notifications/*` to API Gateway/Lambda; local development uses Vite proxies.
- Keep authentication/JWT/RBAC inside the Inventory Management Service; do not create a separate auth microservice.
- Keep the two backend capabilities and their database ownership as documented: Spring Boot Inventory Management Service -> `inventory_db`; AWS Lambda Notification Management Service -> `notification_db`.
- These are two separate PostgreSQL databases, even if hosted on one PostgreSQL server. No cross-database foreign keys or cross-service direct database access.
- No Kafka, RabbitMQ, other message broker, email, SMS, push, or AI unless the project owner explicitly approves a documented architecture change.
- Inventory stock update + stock movement + outbox event must be atomic. Notification processing is asynchronous and idempotent; notification failure must not roll back a committed inventory transaction.
- Do not proceed to the next backend implementation slice until the current slice's required unit and integration tests pass. If a check cannot run, report BLOCKED; never report it as passed.
- Before finishing, update `AI_COLLABORATION.md` so the next agent can continue without guessing.

## Backend lifecycle skill

The mandatory workflow is `.agent/skills/backend-development-lifecycle/SKILL.md`. Follow every gate in it. No instruction in a task prompt to "move fast" or "continue" overrides the test-and-fix gate.

## Shared coordination

All AI agents must read and update `AI_COLLABORATION.md`. Claim work before editing; do not concurrently modify the same files without coordination. Append a dated handoff entry after each meaningful work session. Preserve history; do not erase another agent's notes.

## When diagrams and repository disagree

Stop and investigate. Record:
- the diagram/source file and conflicting repository evidence;
- why the discrepancy matters;
- the smallest safe resolution;
- tests or migration/API impacts;
- whether owner approval is required.

Do not silently rewrite diagrams or code to make the conflict disappear. The project owner decides material architecture changes.


## Mandatory Git workflow

Every agent MUST follow the Git governance section in `.agent/skills/backend-development-lifecycle/SKILL.md`:
- Work only on a dedicated task branch from the latest integration branch.
- Never commit directly to `main`; never force-push or discard unowned changes.
- Use Conventional Commit messages and focused commits.
- The owner has directed that all work remain local: commit the task branch, verify it, then merge locally into `main`. Do not push or create a remote PR unless the owner later requests it.
- Use separate worktrees/isolated checkouts for parallel agents and coordinate file ownership through `AI_COLLABORATION.md`.
- Record branch, commits, PR, tests, blockers, and handoff details in the shared collaboration record.

The project owner/Git Steward should protect `main` with PR and CI requirements. Agents must verify settings rather than assume protection exists.
