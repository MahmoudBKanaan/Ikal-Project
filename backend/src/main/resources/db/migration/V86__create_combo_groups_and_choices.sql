-- SKB v3 section 4.3: normalized, brand-neutral structure for combo meals.
CREATE TABLE combo_groups (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    required BOOLEAN NOT NULL,
    min_selections INTEGER NOT NULL,
    max_selections INTEGER NOT NULL,
    sort_order INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_combo_groups_names_not_blank CHECK (btrim(name_en) <> '' AND btrim(name_ar) <> ''),
    CONSTRAINT ck_combo_groups_selection_range CHECK (
        min_selections >= 0 AND max_selections >= min_selections
        AND (NOT required OR min_selections >= 1)),
    CONSTRAINT ck_combo_groups_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_combo_groups_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_combo_groups_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_combo_groups_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_combo_groups_version_non_negative CHECK (version >= 0)
);

CREATE TABLE combo_choices (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    combo_group_id UUID NOT NULL REFERENCES combo_groups(id),
    component_menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    quantity INTEGER NOT NULL,
    price_delta NUMERIC(19, 4) NOT NULL,
    sort_order INTEGER NOT NULL,
    default_choice BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_combo_choices_group_component UNIQUE (combo_group_id, component_menu_item_id),
    CONSTRAINT ck_combo_choices_quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_combo_choices_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_combo_choices_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_combo_choices_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_combo_choices_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_combo_choices_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_combo_groups_menu_item_order ON combo_groups (menu_item_id, sort_order);
CREATE INDEX ix_combo_choices_group_order ON combo_choices (combo_group_id, sort_order);
CREATE INDEX ix_combo_choices_component_item ON combo_choices (component_menu_item_id);
CREATE INDEX ix_combo_groups_deleted_at ON combo_groups (deleted_at);
CREATE INDEX ix_combo_choices_deleted_at ON combo_choices (deleted_at);
