-- Run once as a PostgreSQL administrator while connected to the postgres database.
-- psql \password prompts keep service passwords out of this file and shell history.
CREATE ROLE inventory_app LOGIN;
\password inventory_app
CREATE DATABASE inventory_db OWNER inventory_app;
REVOKE CONNECT ON DATABASE inventory_db FROM PUBLIC;

CREATE ROLE notification_app LOGIN;
\password notification_app
CREATE DATABASE notification_db OWNER notification_app;
REVOKE CONNECT ON DATABASE notification_db FROM PUBLIC;