CREATE TABLE management_order_command_receipts (
    id UUID PRIMARY KEY,
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    request_fingerprint VARCHAR(64) NOT NULL,
    order_id UUID NOT NULL REFERENCES orders(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_management_order_command_key UNIQUE (ikal_company_id, idempotency_key),
    CONSTRAINT ck_management_order_command_key
        CHECK (idempotency_key ~ '^[A-Za-z0-9._:-]{8,128}$')
);

CREATE INDEX ix_management_order_command_created
    ON management_order_command_receipts (ikal_company_id, created_at DESC);
