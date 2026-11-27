-- Run once as a PostgreSQL administrator while connected to the postgres database.
-- psql \password prompts keep service passwords out of this file and shell history.
CREATE ROLE inventory_app LOGIN;
\password inventory_app
CREATE DATABASE inventory_db OWNER inventory_app;
REVOKE CONNECT ON DATABASE inventory_db FROM PUBLIC;

CREATE ROLE notification_app LOGIN;
\password notification_app
GRANT CONNECT ON DATABASE inventory_db TO notification_app;

\connect inventory_db

REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE, CREATE ON SCHEMA public TO inventory_app;

CREATE SCHEMA IF NOT EXISTS notification AUTHORIZATION notification_app;
ALTER ROLE notification_app IN DATABASE inventory_db SET search_path TO notification;
