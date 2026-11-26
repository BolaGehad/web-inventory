# Antigravity implementation brief — Apex Inventory

Read the architecture PDF/DOCX and every Mermaid source before modifying the repository.

## Agreed architecture
- Preserve the existing React frontend.
- CloudFront serves the SPA and reverse-proxies APIs.
- Inventory Management Service: Java + Spring Boot, deployed as a Kubernetes workload. Authentication and authorization remain inside this service in the current baseline.
- Notification Management Service: Java AWS Lambda, exposed synchronously through API Gateway and invoked asynchronously by Inventory for stock-threshold events.
- Two separate PostgreSQL databases on the same PostgreSQL server initially: `inventory_db` and `notification_db`.
- Inventory owns products, categories, stock, movements and user/authentication data. Notification owns notification rules, preferences, read and resolved state.
- No Kafka, RabbitMQ, Docker Compose, SMS, email or push notifications for stock alerts. Notifications are in-app only.
- Do not add a separate Authentication microservice.

## CloudFront routes
- `/` -> React static build with SPA fallback.
- `/api/v1/*` -> Inventory Service.
- `/api/notifications/*` -> API Gateway -> Notification Lambda.

## Required stock transaction
1. Validate JWT, role and request.
2. Lock the product row or use a safe conditional update.
3. Validate resulting quantity is not negative.
4. Update product quantity.
5. Insert stock movement.
6. If a threshold transition occurred, insert an outbox event in the same transaction.
7. Commit.
8. Dispatch the pending outbox event asynchronously to Lambda.
9. Lambda uses eventId + recipientId idempotency and creates an in-app notification.
10. Notification failure must never roll back committed stock.

## Execution order
M0 inspect existing repository and report findings; preserve frontend.
M1 database migrations and separate database roles.
M2 Inventory Service APIs and auth/RBAC.
M3 stock transaction, movement ledger and outbox.
M4 Notification Lambda, API Gateway and idempotency.
M5 CloudFront and React API integration.
M6 local Kubernetes + SAM integration.
M7 CI/CD.
M8 cloud deployment only after infrastructure decisions are confirmed.

Do not invent cloud IDs, credentials, domains or Kubernetes provider. Do not run destructive operations without approval. Run tests after every milestone.
