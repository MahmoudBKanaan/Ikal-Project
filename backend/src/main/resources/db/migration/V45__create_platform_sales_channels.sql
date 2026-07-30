-- SKB v3 §29.1 / §34: database-backed sales-channel catalog with a globally unique code.
CREATE TABLE sales_channels (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(80) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_sales_channels_code UNIQUE (code),
    CONSTRAINT ck_sales_channels_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_sales_channels_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_sales_channels_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_sales_channels_type_not_blank CHECK (btrim(type) <> ''),
    CONSTRAINT ck_sales_channels_status_not_blank CHECK (btrim(status) <> ''),
    CONSTRAINT ck_sales_channels_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_sales_channels_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_sales_channels_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_sales_channels_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_sales_channels_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_sales_channels_type ON sales_channels (type);
CREATE INDEX ix_sales_channels_status ON sales_channels (status);
CREATE INDEX ix_sales_channels_deleted_at ON sales_channels (deleted_at);
