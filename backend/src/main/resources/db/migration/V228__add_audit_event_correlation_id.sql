ALTER TABLE audit_events
    ADD COLUMN correlation_id VARCHAR(180);

ALTER TABLE audit_events DISABLE TRIGGER trg_audit_events_prevent_update;

UPDATE audit_events
SET correlation_id = request_id::text
WHERE correlation_id IS NULL
  AND request_id IS NOT NULL;

ALTER TABLE audit_events ENABLE TRIGGER trg_audit_events_prevent_update;

CREATE INDEX idx_audit_events_company_correlation_created
    ON audit_events (ikal_company_id, correlation_id, created_at DESC)
    WHERE correlation_id IS NOT NULL;
