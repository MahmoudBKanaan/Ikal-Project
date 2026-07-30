-- SKB v3 section 19.10: ordered menu-item to modifier-group associations.
CREATE TABLE menu_item_modifier_groups (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    modifier_group_id UUID NOT NULL REFERENCES modifier_groups(id),
    sort_order INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_menu_item_modifier_groups_item_group
        UNIQUE (menu_item_id, modifier_group_id),
    CONSTRAINT ck_menu_item_modifier_groups_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_menu_item_modifier_groups_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_menu_item_modifier_groups_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_menu_item_modifier_groups_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_menu_item_modifier_groups_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_menu_item_modifier_groups_item_order
    ON menu_item_modifier_groups (menu_item_id, sort_order);
CREATE INDEX ix_menu_item_modifier_groups_group_id
    ON menu_item_modifier_groups (modifier_group_id);
CREATE INDEX ix_menu_item_modifier_groups_deleted_at
    ON menu_item_modifier_groups (deleted_at);
