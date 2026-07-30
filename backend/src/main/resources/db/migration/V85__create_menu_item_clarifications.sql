-- SKB v3 section 4.1: explicit duplicate/alias/SKU clarification without automatic merging.
CREATE TABLE menu_item_clarifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    source_menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    target_menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    source_product_variant_id UUID REFERENCES product_variants(id),
    target_product_variant_id UUID REFERENCES product_variants(id),
    clarification_type VARCHAR(50) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_menu_item_clarifications_source_target
        UNIQUE (source_menu_item_id, target_menu_item_id),
    CONSTRAINT ck_menu_item_clarifications_distinct_items
        CHECK (source_menu_item_id <> target_menu_item_id),
    CONSTRAINT ck_menu_item_clarifications_type_valid
        CHECK (clarification_type IN ('DUPLICATE', 'ALIAS', 'SEPARATE_SKU')),
    CONSTRAINT ck_menu_item_clarifications_reason_not_blank CHECK (btrim(reason) <> ''),
    CONSTRAINT ck_menu_item_clarifications_separate_sku CHECK (
        clarification_type <> 'SEPARATE_SKU'
        OR
        (source_product_variant_id IS NOT NULL
            AND target_product_variant_id IS NOT NULL
            AND source_product_variant_id <> target_product_variant_id)),
    CONSTRAINT ck_menu_item_clarifications_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_menu_item_clarifications_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_menu_item_clarifications_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_menu_item_clarifications_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_menu_item_clarifications_source_item
    ON menu_item_clarifications (source_menu_item_id);
CREATE INDEX ix_menu_item_clarifications_target_item
    ON menu_item_clarifications (target_menu_item_id);
CREATE INDEX ix_menu_item_clarifications_type
    ON menu_item_clarifications (clarification_type);
CREATE INDEX ix_menu_item_clarifications_deleted_at
    ON menu_item_clarifications (deleted_at);
