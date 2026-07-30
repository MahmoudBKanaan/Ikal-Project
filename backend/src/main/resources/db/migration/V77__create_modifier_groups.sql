-- SKB v3 section 19.8: brand-owned modifier selection groups.
CREATE TABLE modifier_groups (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand_id UUID NOT NULL REFERENCES brands(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    required BOOLEAN NOT NULL,
    min_selections INTEGER NOT NULL,
    max_selections INTEGER NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_modifier_groups_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_modifier_groups_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_modifier_groups_min_non_negative CHECK (min_selections >= 0),
    CONSTRAINT ck_modifier_groups_max_non_negative CHECK (max_selections >= 0),
    CONSTRAINT ck_modifier_groups_selection_range CHECK (max_selections >= min_selections),
    CONSTRAINT ck_modifier_groups_required_minimum CHECK (NOT required OR min_selections >= 1),
    CONSTRAINT ck_modifier_groups_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_modifier_groups_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_modifier_groups_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_modifier_groups_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_modifier_groups_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_modifier_groups_brand_status ON modifier_groups (brand_id, status);
CREATE INDEX ix_modifier_groups_deleted_at ON modifier_groups (deleted_at);
