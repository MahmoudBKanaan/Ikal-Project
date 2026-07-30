-- SKB 21.1 / 34: tenant-scoped payment metadata; never store cardholder data or secrets.
CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    method VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    amount NUMERIC(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    provider VARCHAR(100),
    provider_payment_id VARCHAR(255),
    provider_reference VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_payments_provider_payment UNIQUE (provider, provider_payment_id),
    CONSTRAINT ck_payments_method CHECK
        (method IN ('CASH','CARD','MADA','APPLE_PAY','STC_PAY','BANK_TRANSFER','PLATFORM')),
    CONSTRAINT ck_payments_status CHECK
        (status IN ('INITIATED','AUTHORIZED','CAPTURED','FAILED','CANCELLED',
                    'REFUNDED','PARTIALLY_REFUNDED')),
    CONSTRAINT ck_payments_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_payments_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_payments_provider_not_blank CHECK
        (provider IS NULL OR btrim(provider) <> ''),
    CONSTRAINT ck_payments_provider_payment_id_not_blank CHECK
        (provider_payment_id IS NULL OR btrim(provider_payment_id) <> ''),
    CONSTRAINT ck_payments_provider_reference_not_blank CHECK
        (provider_reference IS NULL OR btrim(provider_reference) <> ''),
    CONSTRAINT ck_payments_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_payments_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_payments_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_payments_company ON payments (ikal_company_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_payments_order ON payments (order_id, created_at) WHERE deleted_at IS NULL;
CREATE INDEX ix_payments_status ON payments (status) WHERE deleted_at IS NULL;
