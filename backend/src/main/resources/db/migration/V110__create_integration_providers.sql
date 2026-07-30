-- SKB 28.1 / 34: database-backed bilingual integration provider catalog.
CREATE TABLE integration_providers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(80) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_integration_providers_code UNIQUE (code),
    CONSTRAINT ck_integration_providers_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_integration_providers_code_format CHECK (code ~ '^[A-Z][A-Z0-9_]{0,79}$'),
    CONSTRAINT ck_integration_providers_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_integration_providers_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_integration_providers_type_valid CHECK (type IN
        ('ORDER_PLATFORM','PAYMENT_GATEWAY','MESSAGING','IDENTITY','FILE_STORAGE','OTHER')),
    CONSTRAINT ck_integration_providers_status_valid CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_integration_providers_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_integration_providers_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_integration_providers_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_integration_providers_type ON integration_providers (type);
CREATE INDEX ix_integration_providers_status ON integration_providers (status);
CREATE INDEX ix_integration_providers_deleted_at ON integration_providers (deleted_at);
