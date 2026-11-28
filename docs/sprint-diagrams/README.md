# Sprint 4 — Architecture Diagrams
## Apex Inventory Smart Inventory Management System

> **Scope:** All nine Sprint 4 feature areas represented as one coherent system in exactly five deliverables.

---

## Deliverables

| File | Deliverable | Description |
|------|------------|-------------|
| [`01_system_context.mmd`](./01_system_context.mmd) | **Deliverable 1** — System Context | Full system boundary: all actors, all Sprint 4 interactions, all services |
| [`02a_module_structure.mmd`](./02a_module_structure.mmd) | **Deliverable 2A** — Module Structure | Four-layer decomposition: Presentation → API → Domain → Persistence |
| [`02b_class_diagram.mmd`](./02b_class_diagram.mmd) | **Deliverable 2B** — Class Diagram | UML class diagram: core entities with attributes and relationships |
| [`02c_uses_diagram.mmd`](./02c_uses_diagram.mmd) | **Deliverable 2C** — Uses Diagram | Logical module dependency graph (UI → API → Domain → Entities) |
| [`03_component_connector.mmd`](./03_component_connector.mmd) | **Deliverable 3** — C&C Structure | Runtime components: filters, controllers, services, repositories, dispatchers, protocols |
| [`04_cc_allocation.mmd`](./04_cc_allocation.mmd) | **Deliverable 4** — C&C + Deployment | Unified physical + runtime: Browser → CloudFront → IMS → PostgreSQL → Lambda → API Gateway |
| [`05_sequence_bundle.mmd`](./05_sequence_bundle.mmd) | **Deliverable 5** — Sequence Bundle (index) | Index of all five runtime sequence flows |
| [`05a_seq_login.mmd`](./05a_seq_login.mmd) | Sequence 1 | Login / RBAC / Branch Context |
| [`05b_seq_stock.mmd`](./05b_seq_stock.mmd) | Sequence 2 | Product + Branch Inventory Update (atomic TX) |
| [`05c_seq_notification.mmd`](./05c_seq_notification.mmd) | Sequence 3 | Threshold Notification (Outbox → Lambda → UI) |
| [`05d_seq_dashboard.mmd`](./05d_seq_dashboard.mmd) | Sequence 4 | Dashboard / Report Request + CSV Export |
| [`05e_seq_user_admin.mmd`](./05e_seq_user_admin.mmd) | Sequence 5 | User / Role / Branch Administration |

---

## Sprint 4 Feature Coverage

| # | Feature Area | Covered In |
|---|-------------|-----------|
| 1 | Authentication / RBAC / Profile | D1, D2, D3, D4, SEQ-1 |
| 2 | Branch Management / Active Branch Context | D1, D2, D3, D4, SEQ-1, SEQ-2 |
| 3 | Products & Categories | D1, D2, D3, D4, SEQ-2 |
| 4 | Stock Operations / Inventory History | D1, D2, D3, D4, SEQ-2 |
| 5 | Stock Threshold Notifications | D1, D3, D4, SEQ-3 |
| 6 | Live Inventory Dashboard | D1, D2, D3, D4, SEQ-4 |
| 7 | Inventory Reports & Exports | D1, D2, D3, D4, SEQ-4 |
| 8 | User / Role / Branch Administration | D1, D2, D3, D4, SEQ-5 |
| 9 | Onboarding / Application States | D1, D2 |

---

## System Vocabulary (consistent across all diagrams)

**Actors:** `SYSTEM_ADMINISTRATOR` · `INVENTORY_MANAGER` · `INVENTORY_STAFF`

**Core Entities:** `User` · `Role` · `Branch` · `BranchMembership` · `Product` · `Category` · `BranchInventory` · `StockMovement` · `OutboxEvent` · `Notification`

**Services:** `Inventory Management Service` · `Notification Lambda` · `Notification API`

**Infrastructure:** `React Web Application` · `CloudFront` · `API Gateway` · `PostgreSQL` · `Transactional Outbox`

---

## How to Render

### Option A — Mermaid Live Editor
1. Open [mermaid.live](https://mermaid.live)
2. Paste the contents of any `.mmd` file

### Option B — VS Code
Install the **Mermaid Preview** extension, then open any `.mmd` file and press `Ctrl+Shift+P → Mermaid: Preview`.

### Option C — Draw.io
1. Open [draw.io](https://app.diagrams.net)
2. Extras → Edit Diagram → paste Mermaid source

---

*Generated for Sprint 4 · Apex Inventory · $(date)*
