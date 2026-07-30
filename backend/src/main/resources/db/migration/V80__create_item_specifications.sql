-- SKB v3 section 19.11: customer-selectable menu-item characteristics.
CREATE TABLE item_specifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    required BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_item_specifications_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_item_specifications_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_item_specifications_type_valid CHECK (type IN (
        'SIZE', 'BREAD_TYPE', 'MEAT_TYPE', 'RICE_TYPE', 'SWEETNESS_LEVEL', 'TEMPERATURE')),
    CONSTRAINT ck_item_specifications_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_item_specifications_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_item_specifications_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_item_specifications_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_item_specifications_item_type
    ON item_specifications (menu_item_id, type);
CREATE INDEX ix_item_specifications_deleted_at ON item_specifications (deleted_at);
