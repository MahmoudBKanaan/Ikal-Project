-- SKB v3 section 19.12: ordered values for customer-selectable specifications.
CREATE TABLE item_specification_options (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    specification_id UUID NOT NULL REFERENCES item_specifications(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    price_delta NUMERIC(19, 4) NOT NULL,
    sort_order INTEGER NOT NULL,
    default_option BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_item_specification_options_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_item_specification_options_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_item_specification_options_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_item_specification_options_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_item_specification_options_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_item_specification_options_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_item_specification_options_version_non_negative CHECK (version >= 0)
);

CREATE UNIQUE INDEX uq_item_specification_options_active_default
    ON item_specification_options (specification_id)
    WHERE default_option = true AND deleted_at IS NULL;
CREATE INDEX ix_item_specification_options_specification_order
    ON item_specification_options (specification_id, sort_order);
CREATE INDEX ix_item_specification_options_deleted_at
    ON item_specification_options (deleted_at);
