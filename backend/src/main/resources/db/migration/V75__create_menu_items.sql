-- SKB v3 §19.6: brand-specific MenuItems with optional reusable Product identity.
CREATE TABLE menu_items (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    menu_id UUID NOT NULL REFERENCES menus(id),
    menu_category_id UUID NOT NULL REFERENCES menu_categories(id),
    product_id UUID REFERENCES products(id),
    display_name_en VARCHAR(255) NOT NULL,
    display_name_ar VARCHAR(255) NOT NULL,
    description_en TEXT NOT NULL,
    description_ar TEXT NOT NULL,
    image_file_id VARCHAR(255),
    estimated_prep_minutes INTEGER NOT NULL,
    preparation_station VARCHAR(50),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_menu_items_display_name_en_not_blank CHECK (btrim(display_name_en) <> ''),
    CONSTRAINT ck_menu_items_display_name_ar_not_blank CHECK (btrim(display_name_ar) <> ''),
    CONSTRAINT ck_menu_items_description_en_not_blank CHECK (btrim(description_en) <> ''),
    CONSTRAINT ck_menu_items_description_ar_not_blank CHECK (btrim(description_ar) <> ''),
    CONSTRAINT ck_menu_items_prep_minutes_non_negative CHECK (estimated_prep_minutes >= 0),
    CONSTRAINT ck_menu_items_station_valid CHECK (preparation_station IS NULL OR preparation_station IN
        ('GRILL', 'FRYER', 'PREP', 'BEVERAGE', 'DESSERT', 'PACKING')),
    CONSTRAINT ck_menu_items_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_menu_items_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_menu_items_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_menu_items_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_menu_items_version_non_negative CHECK (version >= 0)
);
CREATE INDEX ix_menu_items_company_brand_menu ON menu_items (ikal_company_id, brand_id, menu_id);
CREATE INDEX ix_menu_items_menu_category_id ON menu_items (menu_category_id);
CREATE INDEX ix_menu_items_product_id ON menu_items (product_id);
CREATE INDEX ix_menu_items_status ON menu_items (status);
CREATE INDEX ix_menu_items_deleted_at ON menu_items (deleted_at);
