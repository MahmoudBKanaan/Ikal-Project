-- SKB v3 section 22.3 and section 10.1: customer consent evidence.
CREATE TABLE customer_consents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    type VARCHAR(50) NOT NULL,
    granted BOOLEAN NOT NULL,
    granted_at TIMESTAMPTZ,
    withdrawn_at TIMESTAMPTZ,
    source VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_customer_consents_customer_type UNIQUE (customer_id, type),
    CONSTRAINT ck_customer_consents_type_valid CHECK (type IN (
        'CUSTOMER_PRIVACY_NOTICE', 'TERMS_AND_CONDITIONS',
        'MARKETING', 'ANALYTICS_COOKIES')),
    CONSTRAINT ck_customer_consents_source_not_blank CHECK (btrim(source) <> ''),
    CONSTRAINT ck_customer_consents_state_timestamps CHECK (
        (granted = true AND granted_at IS NOT NULL AND withdrawn_at IS NULL)
        OR (granted = false AND granted_at IS NOT NULL AND withdrawn_at IS NOT NULL
            AND withdrawn_at >= granted_at)),
    CONSTRAINT ck_customer_consents_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_consents_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_customer_consents_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_customer_consents_customer_id
    ON customer_consents (customer_id) WHERE deleted_at IS NULL;
