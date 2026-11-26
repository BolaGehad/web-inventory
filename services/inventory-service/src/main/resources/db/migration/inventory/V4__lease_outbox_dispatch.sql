ALTER TABLE outbox_events
  ADD COLUMN lease_token UUID,
  ADD COLUMN lease_until TIMESTAMPTZ;

ALTER TABLE outbox_events
  ADD CONSTRAINT outbox_status_check
  CHECK (status IN ('PENDING', 'IN_FLIGHT', 'DISPATCHED', 'FAILED'));

CREATE INDEX idx_outbox_expired_leases
  ON outbox_events (lease_until)
  WHERE status = 'IN_FLIGHT';
