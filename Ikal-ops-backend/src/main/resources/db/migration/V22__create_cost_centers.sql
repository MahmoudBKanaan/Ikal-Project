CREATE TABLE cost_centers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    code VARCHAR(80) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_cost_centers_legal_entity_code UNIQUE (legal_entity_id, code),
    CONSTRAINT ck_cost_centers_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_cost_centers_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_cost_centers_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_cost_centers_status_not_blank CHECK (btrim(status) <> ''),
    CONSTRAINT ck_cost_centers_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_cost_centers_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_cost_centers_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_cost_centers_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_cost_centers_legal_entity_id ON cost_centers (legal_entity_id);
CREATE INDEX ix_cost_centers_brand_id ON cost_centers (brand_id);
CREATE INDEX ix_cost_centers_status ON cost_centers (status);
CREATE INDEX ix_cost_centers_deleted_at ON cost_centers (deleted_at);
