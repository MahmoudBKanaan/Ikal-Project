-- SKB 6.1 / 28.4: inbound idempotency ledger for external integration events.
CREATE TABLE inbox_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    provider VARCHAR(80) NOT NULL,
    external_event_id VARCHAR(255) NOT NULL,
    payload_hash VARCHAR(64) NOT NULL,
    status VARCHAR(30) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_inbox_events_provider_external UNIQUE (provider, external_event_id),
    CONSTRAINT ck_inbox_events_provider_format CHECK (provider ~ '^[A-Z][A-Z0-9_]{0,79}$'),
    CONSTRAINT ck_inbox_events_external_id_not_blank CHECK (btrim(external_event_id) <> ''),
    CONSTRAINT ck_inbox_events_payload_hash CHECK (payload_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_inbox_events_status_valid
        CHECK (status IN ('RECEIVED','PROCESSING','PROCESSED','FAILED')),
    CONSTRAINT ck_inbox_events_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_inbox_events_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_inbox_events_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_inbox_events_status_received_at ON inbox_events (status, received_at)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_inbox_events_payload_hash ON inbox_events (payload_hash);
CREATE INDEX ix_inbox_events_deleted_at ON inbox_events (deleted_at);
