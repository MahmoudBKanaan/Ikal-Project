-- KB §29 / §61.39: tenant-owned platform payloads, provider event identity and ordering.
ALTER TABLE platform_order_payloads
    ADD COLUMN ikal_company_id UUID,
    ADD COLUMN provider_code VARCHAR(80),
    ADD COLUMN external_event_id VARCHAR(255),
    ADD COLUMN event_sequence BIGINT,
    ADD COLUMN provider_occurred_at TIMESTAMPTZ,
    ADD COLUMN processing_attempt_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN failure_code VARCHAR(80),
    ADD COLUMN last_error VARCHAR(1000),
    ADD COLUMN last_attempt_at TIMESTAMPTZ;

UPDATE platform_order_payloads payload
SET ikal_company_id = COALESCE(
        (SELECT account.ikal_company_id FROM integration_accounts account
         WHERE account.id = payload.integration_account_id),
        (SELECT company.id FROM ikal_companies company
         ORDER BY company.created_at, company.id LIMIT 1)),
    provider_code = 'LEGACY',
    external_event_id = payload.external_order_id;

-- Legacy failures predate structured diagnostics; preserve them with explicit migration metadata.
UPDATE platform_order_payloads
SET failure_code = 'LEGACY_FAILURE',
    last_error = 'Migrated platform payload failure'
WHERE status = 'FAILED';

ALTER TABLE platform_order_payloads
    ALTER COLUMN ikal_company_id SET NOT NULL,
    ALTER COLUMN provider_code SET NOT NULL,
    ALTER COLUMN external_event_id SET NOT NULL,
    ADD CONSTRAINT fk_platform_order_company
        FOREIGN KEY (ikal_company_id) REFERENCES ikal_companies(id),
    ADD CONSTRAINT ck_platform_order_provider_code
        CHECK (provider_code ~ '^[A-Z][A-Z0-9_]{0,79}$'),
    ADD CONSTRAINT ck_platform_order_event_id
        CHECK (btrim(external_event_id) <> ''),
    ADD CONSTRAINT ck_platform_order_event_sequence
        CHECK (event_sequence IS NULL OR event_sequence > 0),
    ADD CONSTRAINT ck_platform_order_attempts
        CHECK (processing_attempt_count >= 0),
    ADD CONSTRAINT ck_platform_order_failure_metadata CHECK (
        (status = 'FAILED' AND failure_code IS NOT NULL AND last_error IS NOT NULL)
        OR (status <> 'FAILED' AND failure_code IS NULL AND last_error IS NULL));

CREATE UNIQUE INDEX uq_platform_order_provider_event
    ON platform_order_payloads (provider_code, external_event_id)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_platform_order_company_search
    ON platform_order_payloads (ikal_company_id, created_at DESC, id DESC)
    WHERE deleted_at IS NULL;

CREATE TABLE platform_order_event_cursors (
    integration_account_id UUID PRIMARY KEY REFERENCES integration_accounts(id),
    last_sequence BIGINT NOT NULL CHECK (last_sequence > 0),
    last_external_event_id VARCHAR(255) NOT NULL CHECK (btrim(last_external_event_id) <> ''),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON COLUMN platform_order_payloads.raw_payload_json IS
    'Restricted provider payload: expose only with integration.payload.raw.read and audit the read.';
