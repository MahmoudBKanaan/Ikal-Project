-- SKB v3 §19.4: bilingual Menus owned by Brands.
CREATE TABLE menus (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand_id UUID NOT NULL REFERENCES brands(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_menus_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_menus_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_menus_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_menus_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_menus_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_menus_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_menus_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_menus_brand_id ON menus (brand_id);
CREATE INDEX ix_menus_status ON menus (status);
CREATE INDEX ix_menus_deleted_at ON menus (deleted_at);
