-- SKB 6.1 / 28.3: durable transactional outbox for reliable asynchronous integration.
CREATE TABLE outbox_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    aggregate_type VARCHAR(120) NOT NULL,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(160) NOT NULL,
    payload_json JSONB NOT NULL,
    status VARCHAR(30) NOT NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_outbox_events_aggregate_type_not_blank CHECK (btrim(aggregate_type) <> ''),
    CONSTRAINT ck_outbox_events_event_type_not_blank CHECK (btrim(event_type) <> ''),
    CONSTRAINT ck_outbox_events_status_valid CHECK
        (status IN ('PENDING','PROCESSING','FAILED','PUBLISHED','DEAD_LETTER')),
    CONSTRAINT ck_outbox_events_attempt_count_non_negative CHECK (attempt_count >= 0),
    CONSTRAINT ck_outbox_events_retry_schedule CHECK
        ((status IN ('PENDING','FAILED') AND next_attempt_at IS NOT NULL)
         OR (status IN ('PROCESSING','PUBLISHED','DEAD_LETTER') AND next_attempt_at IS NULL)),
    CONSTRAINT ck_outbox_events_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_outbox_events_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_outbox_events_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_outbox_events_due
    ON outbox_events (status, next_attempt_at, created_at)
    WHERE deleted_at IS NULL AND status IN ('PENDING','FAILED');
CREATE INDEX ix_outbox_events_aggregate
    ON outbox_events (aggregate_type, aggregate_id, created_at);
CREATE INDEX ix_outbox_events_deleted_at ON outbox_events (deleted_at);
