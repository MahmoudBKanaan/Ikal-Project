CREATE TABLE outlets (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    outlet_type VARCHAR(50) NOT NULL,
    address_en TEXT,
    address_ar TEXT,
    city VARCHAR(120),
    latitude NUMERIC(9, 6),
    longitude NUMERIC(9, 6),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_outlets_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_outlets_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_outlets_outlet_type_not_blank CHECK (btrim(outlet_type) <> ''),
    CONSTRAINT ck_outlets_status_not_blank CHECK (btrim(status) <> ''),
    CONSTRAINT ck_outlets_latitude_range CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_outlets_longitude_range CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_outlets_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_outlets_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_outlets_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_outlets_version_non_negative CHECK (version >= 0)
);

CREATE TABLE kitchens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    kitchen_type VARCHAR(50) NOT NULL,
    capacity_level INTEGER,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_kitchens_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_kitchens_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_kitchens_kitchen_type_not_blank CHECK (btrim(kitchen_type) <> ''),
    CONSTRAINT ck_kitchens_capacity_level_non_negative CHECK (capacity_level IS NULL OR capacity_level >= 0),
    CONSTRAINT ck_kitchens_status_not_blank CHECK (btrim(status) <> ''),
    CONSTRAINT ck_kitchens_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_kitchens_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_kitchens_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_kitchens_version_non_negative CHECK (version >= 0)
);

CREATE TABLE brand_kitchens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand_id UUID NOT NULL REFERENCES brands(id),
    kitchen_id UUID NOT NULL REFERENCES kitchens(id),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_brand_kitchens_brand_kitchen UNIQUE (brand_id, kitchen_id),
    CONSTRAINT ck_brand_kitchens_status_not_blank CHECK (btrim(status) <> ''),
    CONSTRAINT ck_brand_kitchens_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_brand_kitchens_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_brand_kitchens_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_brand_kitchens_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_outlets_ikal_company_id ON outlets (ikal_company_id);
-- Add indexes for outlets.legal_entity_id (SKB §34 outlet scope).
CREATE INDEX ix_outlets_legal_entity_id ON outlets (legal_entity_id);
CREATE INDEX ix_outlets_brand_id ON outlets (brand_id);
CREATE INDEX ix_outlets_status ON outlets (status);
CREATE INDEX ix_outlets_deleted_at ON outlets (deleted_at);

CREATE INDEX ix_kitchens_ikal_company_id ON kitchens (ikal_company_id);
CREATE INDEX ix_kitchens_outlet_id ON kitchens (outlet_id);
CREATE INDEX ix_kitchens_status ON kitchens (status);
CREATE INDEX ix_kitchens_deleted_at ON kitchens (deleted_at);

CREATE INDEX ix_brand_kitchens_brand_id ON brand_kitchens (brand_id);
CREATE INDEX ix_brand_kitchens_kitchen_id ON brand_kitchens (kitchen_id);
CREATE INDEX ix_brand_kitchens_status ON brand_kitchens (status);
CREATE INDEX ix_brand_kitchens_deleted_at ON brand_kitchens (deleted_at);
