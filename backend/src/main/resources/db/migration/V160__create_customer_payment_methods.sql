-- Customer-owned references to provider-tokenized payment methods.
-- Raw PAN, CVV, cardholder data, and provider secrets are deliberately excluded.
CREATE TABLE customer_payment_methods (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    customer_id UUID NOT NULL REFERENCES customers(id),
    provider VARCHAR(100) NOT NULL,
    provider_payment_method_id VARCHAR(255) NOT NULL,
    method VARCHAR(40) NOT NULL,
    card_brand VARCHAR(40) NOT NULL,
    last_four CHAR(4) NOT NULL,
    expiry_month SMALLINT,
    expiry_year SMALLINT,
    default_method BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_customer_payment_methods_method CHECK (method IN ('CARD', 'MADA')),
    CONSTRAINT ck_customer_payment_methods_brand CHECK
        (card_brand IN ('MADA', 'VISA', 'MASTERCARD', 'AMEX', 'OTHER')),
    CONSTRAINT ck_customer_payment_methods_last_four CHECK (last_four ~ '^[0-9]{4}$'),
    CONSTRAINT ck_customer_payment_methods_expiry_pair CHECK
        ((expiry_month IS NULL) = (expiry_year IS NULL)),
    CONSTRAINT ck_customer_payment_methods_expiry_month CHECK
        (expiry_month IS NULL OR expiry_month BETWEEN 1 AND 12),
    CONSTRAINT ck_customer_payment_methods_expiry_year CHECK
        (expiry_year IS NULL OR expiry_year BETWEEN 2020 AND 2200),
    CONSTRAINT ck_customer_payment_methods_provider_not_blank CHECK (btrim(provider) <> ''),
    CONSTRAINT ck_customer_payment_methods_provider_id_not_blank CHECK
        (btrim(provider_payment_method_id) <> ''),
    CONSTRAINT ck_customer_payment_methods_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_payment_methods_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_customer_payment_methods_version_non_negative CHECK (version >= 0)
);

CREATE UNIQUE INDEX uq_customer_payment_methods_provider_token
    ON customer_payment_methods (provider, provider_payment_method_id)
    WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX uq_customer_payment_methods_one_default
    ON customer_payment_methods (customer_id)
    WHERE default_method AND deleted_at IS NULL;
CREATE INDEX ix_customer_payment_methods_customer
    ON customer_payment_methods (customer_id, default_method DESC, created_at)
    WHERE deleted_at IS NULL;
