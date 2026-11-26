# Database ownership and local configuration

Apex Inventory uses two PostgreSQL databases on one server:

- inventory_db, owned by the Inventory Management Service.
- notification_db, owned by the Notification Management Lambda.

The service accounts are separate. Public database connection access is revoked; each service account owns and connects to its own database. Neither database contains a foreign key into the other database. Notification recipient IDs are logical references.

## Provision the local databases

Run scripts/postgres/provision-databases.sql once as a PostgreSQL administrator connected to the postgres database:

~~~powershell
psql -h localhost -U postgres -d postgres -f scripts/postgres/provision-databases.sql
~~~

The script prompts for each account password with psql's \password command. Keep these values in a local secret store or untracked .env file. Do not put them in source control.

## Service environment

The Inventory service reads:

- INVENTORY_DB_URL
- INVENTORY_DB_USERNAME
- INVENTORY_DB_PASSWORD

The Notification Lambda reads:

- NOTIFICATION_DB_URL
- NOTIFICATION_DB_USERNAME
- NOTIFICATION_DB_PASSWORD

The URL validator rejects credentials embedded in JDBC URLs and rejects a URL that points at the other service's database. Inventory checks the connected database name before Flyway applies migrations.

The .env.example file contains local URL/name placeholders. Copy it to .env and set passwords locally, or configure the environment variables directly. The actual .env file is ignored by Git.

Inventory authentication also requires `JWT_PRIVATE_KEY_BASE64`, `JWT_PUBLIC_KEY_BASE64`, `JWT_ISSUER`, and `JWT_AUDIENCE`. Keep the private key in a local secret store or ignored `.env` file. See [authentication.md](authentication.md) for key format, issuer/JWKS, login response, and role details.
