# Apex Inventory

Apex Inventory is a Smart Inventory Management System. The repository starts with the approved architecture baseline and is being implemented in small, tested slices.

## Architecture and project instructions

Read PROJECT_OVERVIEW_AND_EXECUTION_PLAN.md, AGENTS.md, AI_COLLABORATION.md, and .agent/skills/backend-development-lifecycle/SKILL.md before making changes. The architecture specification and Mermaid/PlantUML sources are under docs/architecture/.

The design archive under docs/design-reference/ contains static screen exports; it is not an executable React application. Preserve the frontend when its source is added.

## Current implementation

- services/inventory-service: Spring Boot Inventory service and its Flyway migrations.
- services/notification-service: Notification Lambda configuration and its own Flyway migrations.
- services/database-support: database-target validation shared by both deployable services.
- services/database-integration-tests: disposable PostgreSQL integration tests for the two migration sets and access boundaries.

The Inventory service owns inventory_db. The Notification Lambda owns notification_db. Service credentials are separate, and neither service has access to the other database.

Inventory login and JWT configuration are documented in docs/architecture/authentication.md. The authentication implementation uses RS256 so a compatible API Gateway JWT authorizer can fetch public signing keys from the Inventory service's JWKS metadata.

## Build and verification

The project uses the Maven Wrapper and Java 21. Docker Desktop must be running for the Testcontainers-based HTTP and database integration tests.

~~~powershell
.\mvnw.cmd test
~~~

Run the Inventory unit and HTTP/security integration tests:

~~~powershell
.\mvnw.cmd -pl services/database-support,services/inventory-service,services/notification-service -am test
~~~

Run the PostgreSQL migration and database ownership integration tests:

~~~powershell
.\mvnw.cmd -pl services/database-integration-tests -am test
~~~

## Local databases

See docs/architecture/database-configuration.md and scripts/postgres/provision-databases.sql. Do not use the local bootstrap SQL against production.

# Frontend (local development)

The React application is in `frontend/`. Copy `frontend/.env.example` to `frontend/.env.local`, start the Inventory service on port 8080 and the local Notification API Gateway/SAM endpoint on port 3000, then run:

```powershell
cd frontend
npm install
npm run dev
```

The Vite development server proxies `/api/v1/*` to Inventory and `/api/notifications/*` to the local notification endpoint. Production hosting is AWS CloudFront with a private S3 SPA origin; CloudFront routes those same API prefixes to Inventory and API Gateway respectively. The notification center talks to the Notification Lambda boundary directly through API Gateway; inventory notification delivery remains asynchronous through the outbox.

The Stitch HTML exports are behavior and visual references. Their seeded enterprise/warehouse examples are not live inventory data. The UI does not display them as current operational records.
