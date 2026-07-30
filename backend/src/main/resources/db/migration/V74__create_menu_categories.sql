-- SKB v3 §19.5: ordered hierarchical categories within Menus.
CREATE TABLE menu_categories (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    menu_id UUID NOT NULL REFERENCES menus(id),
    parent_category_id UUID REFERENCES menu_categories(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_menu_categories_not_self_parent CHECK (parent_category_id IS NULL OR parent_category_id <> id),
    CONSTRAINT ck_menu_categories_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_menu_categories_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_menu_categories_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_menu_categories_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_menu_categories_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_menu_categories_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_menu_categories_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_menu_categories_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_menu_categories_menu_id ON menu_categories (menu_id);
CREATE INDEX ix_menu_categories_parent_category_id ON menu_categories (parent_category_id);
CREATE INDEX ix_menu_categories_status ON menu_categories (status);
CREATE INDEX ix_menu_categories_deleted_at ON menu_categories (deleted_at);
