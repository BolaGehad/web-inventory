# Apex Inventory — Complete Architecture Diagram Sources

This package contains editable Mermaid (`.mmd`) and PlantUML (`.puml`) source files only.

## Architecture baseline
- Existing React UI is preserved; no redesign is implied.
- Nginx serves the React SPA and reverse-proxies `/api/v1/` to the Spring Boot Inventory Management Service.
- Nginx routes `/api/notifications/` to API Gateway, which invokes the Notification Management Lambda.
- Inventory Management Service is Java/Spring Boot on Kubernetes. It owns authentication, JWT/RBAC, products, categories, stock operations, stock movements, reporting, transactional outbox, and event dispatch.
- Notification Management Service is AWS Lambda. It owns notification rules, idempotent event processing, in-app notification records, listing, unread count, mark-read, resolve, and optional preferences.
- `inventory_db` and `notification_db` are separate PostgreSQL databases, initially hosted on one PostgreSQL server. Each service has its own DB credentials and can access only its own database.
- The outbox dispatcher is a worker component of the Inventory Management Service codebase (it may run as a worker process/deployment); it is not a third business microservice.\n- Notification API requests must validate the caller JWT and derive recipient identity from trusted claims; never trust a recipient ID supplied by the browser.\n- Inventory invokes Lambda asynchronously through AWS SDK in production. Local development uses a SAM HTTP endpoint behind an adapter/configuration switch.
- No Kafka/RabbitMQ/other broker; no email/SMS/push; no AI.
- Inventory stock transaction + stock movement + outbox event are committed atomically. The dispatcher invokes Lambda asynchronously. Notification processing is idempotent. Notification failure must not roll back a committed inventory transaction.
- Low-stock events are emitted on meaningful threshold transitions, not every stock update.
- Reading a notification and resolving it are distinct states.

## Actors
- **Inventory Staff**: authenticate; view/search products; record stock-in, stock-out, and adjustments; view stock history; view and manage their own in-app notifications.
- **Inventory Manager**: staff capabilities plus manage products/categories, configure minimum-stock thresholds, and view reports.
- **System Administrator**: manage users/roles and system-level configuration.
- **CI/CD Pipeline / DevOps Operator**: builds and publishes images, deploys workloads, and manages infrastructure; not a normal application actor.
- Business Owner, Security Officer, and Developers are stakeholders/concerns, not end-user use-case actors.

## Diagram inventory
### Mermaid
1. System context
2. Use cases
3. Business workflow (BPMN-inspired workflow)
4. DFD Level 1
5. DFD Level 2 — stock transaction and notification dispatch
6. Conceptual ERD
7. Logical ERD
8. Data lineage / event pipeline
9. Activity — stock operation
10. Sequence — authentication
11. Sequence — product/category management
12. Sequence — stock operation
13. Sequence — outbox and Lambda event processing
14. Sequence — notification center
15. Sequence — reporting
16. State machine — notification lifecycle
17. Utility tree — all eight quality attributes
18. Site map / information architecture
19. User flow — stock operation and notification
20. High-level architecture\n21. Physical PostgreSQL ERD\n22. DFD Level 2 — notification processing

### PlantUML
1. Module / package structure
2. Module uses diagram
3. Domain class diagram
4. Object diagram (illustrative runtime snapshot)
5. Component diagram (runtime C&C)
6. Composite structure — Inventory service internals
7. Communication / collaboration diagram
8. Timing diagram — asynchronous low-stock event
9. Container diagram (C4 Level 2 view)
10. Unified C&C + deployment diagram
11. Network topology / security architecture
12. Integration / API architecture
13. Wireframe — dashboard (Salt)
14. Wireframe — inventory list (Salt)
15. Wireframe — stock operation (Salt)
16. UML use-case diagram

## Important modeling boundaries
- Mermaid has no native BPMN notation; the workflow file is explicitly a BPMN-inspired process flow, not a standards-compliant BPMN interchange model.
- The timing diagram models asynchronous event latency and retry behavior, not hard real-time guarantees.
- The object diagram is an illustrative snapshot, not a persisted data export.
- Wireframes are low-fidelity structural sketches in PlantUML Salt. They are not replacements for the existing React UI.
- Production Kubernetes provider, replica topology, disaster-recovery targets, and exact UI route names remain deployment/product decisions and are intentionally not fabricated.
- ERD logical/physical types are proposed implementation mappings. Confirm exact fields and constraints against the existing codebase/migrations before applying them.
