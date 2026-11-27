CREATE ROLE inventory_app LOGIN PASSWORD 'LocalInventoryApp123!';
CREATE DATABASE inventory_db OWNER inventory_app;

CREATE ROLE notification_app LOGIN PASSWORD 'LocalNotificationApp123!';
GRANT CONNECT ON DATABASE inventory_db TO notification_app;

\connect inventory_db postgres

REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE, CREATE ON SCHEMA public TO inventory_app;

CREATE SCHEMA IF NOT EXISTS notification AUTHORIZATION notification_app;
ALTER ROLE notification_app IN DATABASE inventory_db SET search_path TO notification;

SET ROLE notification_app;

CREATE TABLE IF NOT EXISTS notification.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_user_id UUID NOT NULL,
    event_id VARCHAR(80) NOT NULL,
    notification_type VARCHAR(60) NOT NULL,
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    payload JSONB NOT NULL DEFAULT '{}'::JSONB,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    is_resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    CONSTRAINT uq_notifications_event_recipient UNIQUE (event_id, recipient_user_id),
    CONSTRAINT ck_notifications_read_timestamp CHECK (NOT is_read OR read_at IS NOT NULL),
    CONSTRAINT ck_notifications_resolved_timestamp CHECK (NOT is_resolved OR resolved_at IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_notifications_recipient_created ON notification.notifications (recipient_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_recipient_unread ON notification.notifications (recipient_user_id, created_at DESC) WHERE NOT is_read;
CREATE INDEX IF NOT EXISTS idx_notifications_recipient_open ON notification.notifications (recipient_user_id, created_at DESC) WHERE NOT is_resolved;

CREATE TABLE IF NOT EXISTS notification.processed_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(80) NOT NULL,
    recipient_user_id UUID NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_processed_events_event_recipient UNIQUE (event_id, recipient_user_id)
);

RESET ROLE;
