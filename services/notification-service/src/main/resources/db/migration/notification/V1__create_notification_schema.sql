CREATE TABLE notification.notifications (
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

CREATE INDEX idx_notifications_recipient_created ON notification.notifications (recipient_user_id, created_at DESC);
CREATE INDEX idx_notifications_recipient_unread ON notification.notifications (recipient_user_id, created_at DESC) WHERE NOT is_read;
CREATE INDEX idx_notifications_recipient_open ON notification.notifications (recipient_user_id, created_at DESC) WHERE NOT is_resolved;

CREATE TABLE notification.processed_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(80) NOT NULL,
    recipient_user_id UUID NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_processed_events_event_recipient UNIQUE (event_id, recipient_user_id)
);