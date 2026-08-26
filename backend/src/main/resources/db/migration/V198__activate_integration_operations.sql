-- KB §29 / §61.39: tenant-owned provider accounts and auditable integration commands.
ALTER TABLE integration_accounts ADD COLUMN ikal_company_id UUID;

UPDATE integration_accounts account
SET ikal_company_id = COALESCE(
    (SELECT legal_entity.ikal_company_id FROM legal_entities legal_entity
     WHERE legal_entity.id = account.legal_entity_id),
    (SELECT brand.ikal_company_id FROM brands brand WHERE brand.id = account.brand_id),
    (SELECT company.id FROM ikal_companies company ORDER BY company.created_at, company.id LIMIT 1));

ALTER TABLE integration_accounts
    ALTER COLUMN ikal_company_id SET NOT NULL,
    ADD CONSTRAINT fk_integration_accounts_company
        FOREIGN KEY (ikal_company_id) REFERENCES ikal_companies(id);

CREATE INDEX ix_integration_accounts_company_search
    ON integration_accounts (ikal_company_id, display_name, id)
    WHERE deleted_at IS NULL;

ALTER TABLE outbox_events
    ADD COLUMN last_error VARCHAR(1000),
    ADD COLUMN dead_lettered_at TIMESTAMPTZ,
    ADD COLUMN dead_letter_reason VARCHAR(500);

-- Existing dead-letter rows predate reason capture and receive an explicit migration reason.
UPDATE outbox_events
SET dead_lettered_at = COALESCE(updated_at, created_at),
    dead_letter_reason = 'Migrated legacy dead-letter event'
WHERE status = 'DEAD_LETTER';

ALTER TABLE outbox_events ADD CONSTRAINT ck_outbox_dead_letter_metadata CHECK (
    (status = 'DEAD_LETTER' AND dead_lettered_at IS NOT NULL
        AND dead_letter_reason IS NOT NULL AND btrim(dead_letter_reason) <> '')
    OR (status <> 'DEAD_LETTER' AND dead_lettered_at IS NULL
        AND dead_letter_reason IS NULL));

CREATE TABLE integration_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_integration_command_key UNIQUE (ikal_company_id, idempotency_key),
    CONSTRAINT ck_integration_command_key CHECK (btrim(idempotency_key) <> ''),
    CONSTRAINT ck_integration_command_operation CHECK (btrim(operation) <> ''),
    CONSTRAINT ck_integration_command_fingerprint CHECK (
        request_fingerprint ~ '^[0-9a-f]{64}$')
);

CREATE INDEX ix_integration_receipt_created
    ON integration_command_receipts (ikal_company_id, created_at DESC);
