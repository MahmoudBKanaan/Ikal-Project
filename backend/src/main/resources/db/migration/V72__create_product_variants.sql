-- SKB v3 §19.3: bilingual SKU variants owned by one Product.
CREATE TABLE product_variants (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id UUID NOT NULL REFERENCES products(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    sku VARCHAR(100) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_product_variants_sku UNIQUE (sku),
    CONSTRAINT ck_product_variants_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_product_variants_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_product_variants_sku_format CHECK (sku ~ '^[A-Z0-9][A-Z0-9._-]*$'),
    CONSTRAINT ck_product_variants_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_product_variants_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_product_variants_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_product_variants_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_product_variants_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_product_variants_product_id ON product_variants (product_id);
CREATE INDEX ix_product_variants_status ON product_variants (status);
CREATE INDEX ix_product_variants_deleted_at ON product_variants (deleted_at);
