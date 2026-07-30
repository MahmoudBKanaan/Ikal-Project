-- SKB v3 section 22.7: accountable customer blacklist evidence and lifecycle.
CREATE TABLE customer_blacklist_records (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    reason VARCHAR(2000) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NOT NULL REFERENCES app_users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_customer_blacklist_reason_not_blank CHECK (btrim(reason) <> ''),
    CONSTRAINT ck_customer_blacklist_reason_no_control_chars CHECK (reason !~ '[[:cntrl:]]'),
    CONSTRAINT ck_customer_blacklist_status_valid CHECK (status IN ('ACTIVE', 'LIFTED')),
    CONSTRAINT ck_customer_blacklist_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_blacklist_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_customer_blacklist_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_customer_blacklist_customer_created
    ON customer_blacklist_records (customer_id, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX uq_customer_blacklist_one_active
    ON customer_blacklist_records (customer_id)
    WHERE status = 'ACTIVE' AND deleted_at IS NULL;
