-- KB §61.38: idempotency ledger for the canonical file lifecycle mutations.
CREATE TABLE file_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(64) NOT NULL,
    resource_id UUID NOT NULL,
    response_json JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_file_command_key UNIQUE (ikal_company_id, idempotency_key),
    CONSTRAINT ck_file_command_key CHECK (btrim(idempotency_key) <> ''),
    CONSTRAINT ck_file_command_operation CHECK (btrim(operation) <> ''),
    CONSTRAINT ck_file_command_fingerprint CHECK (
        request_fingerprint ~ '^[0-9a-f]{64}$')
);

CREATE INDEX ix_file_command_receipts_created
    ON file_command_receipts (ikal_company_id, created_at DESC);
