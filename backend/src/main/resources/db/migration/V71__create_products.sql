-- SKB v3 §19.2: reusable internal product/SKU identities scoped to the Ikal company.
CREATE TABLE products (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    product_category_id UUID REFERENCES product_categories(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    product_type VARCHAR(50) NOT NULL,
    base_unit VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_products_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_products_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_products_type_valid CHECK (
        product_type IN ('RAW_MATERIAL', 'SEMI_FINISHED', 'FINISHED_GOOD', 'PACKAGING')
    ),
    CONSTRAINT ck_products_base_unit_not_blank CHECK (btrim(base_unit) <> ''),
    CONSTRAINT ck_products_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_products_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_products_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_products_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_products_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_products_ikal_company_id ON products (ikal_company_id);
CREATE INDEX ix_products_product_category_id ON products (product_category_id);
CREATE INDEX ix_products_product_type ON products (product_type);
CREATE INDEX ix_products_status ON products (status);
CREATE INDEX ix_products_deleted_at ON products (deleted_at);
