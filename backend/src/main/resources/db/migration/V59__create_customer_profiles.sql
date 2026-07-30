-- SKB v3 §22.1: customer business profiles are separate from AppUser authentication records.
CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    app_user_id UUID REFERENCES app_users(id),
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(50) NOT NULL,
    email VARCHAR(255),
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING_VERIFICATION',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_customers_app_user_id UNIQUE (app_user_id),
    CONSTRAINT ck_customers_full_name_not_blank CHECK (btrim(full_name) <> ''),
    CONSTRAINT ck_customers_phone_not_blank CHECK (btrim(phone) <> ''),
    CONSTRAINT ck_customers_email_not_blank CHECK (email IS NULL OR btrim(email) <> ''),
    CONSTRAINT ck_customers_status_valid CHECK (
        status IN ('PENDING_VERIFICATION', 'ACTIVE', 'INACTIVE', 'BLOCKED')),
    CONSTRAINT ck_customers_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customers_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL) OR
        (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_customers_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_customers_ikal_company_id ON customers (ikal_company_id);
CREATE INDEX ix_customers_phone ON customers (phone);
CREATE INDEX ix_customers_email_ci ON customers (lower(email)) WHERE email IS NOT NULL;
