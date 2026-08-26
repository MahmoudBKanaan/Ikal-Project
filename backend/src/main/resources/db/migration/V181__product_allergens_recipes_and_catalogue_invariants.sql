-- KB §29 ProductCategory hierarchy; ProductVariant barcode/unit; Allergen/ProductAllergen; Recipe/RecipeLine.

ALTER TABLE product_categories
    ADD COLUMN IF NOT EXISTS parent_id UUID REFERENCES product_categories (id);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_product_categories_parent_not_self'
    ) THEN
        ALTER TABLE product_categories
            ADD CONSTRAINT ck_product_categories_parent_not_self
            CHECK (parent_id IS DISTINCT FROM id);
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS ix_product_categories_parent_id ON product_categories (parent_id);

ALTER TABLE product_variants
    ADD COLUMN IF NOT EXISTS barcode VARCHAR(64),
    ADD COLUMN IF NOT EXISTS unit VARCHAR(50);

CREATE TABLE IF NOT EXISTS allergens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(40) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_allergens_code UNIQUE (code),
    CONSTRAINT ck_allergens_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_allergens_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_allergens_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_allergens_status_values CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_allergens_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_allergens_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_allergens_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_allergens_version_non_negative CHECK (version >= 0)
);

CREATE TABLE IF NOT EXISTS product_allergens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id UUID NOT NULL REFERENCES products (id),
    product_variant_id UUID REFERENCES product_variants (id),
    allergen_id UUID NOT NULL REFERENCES allergens (id),
    presence_type VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_product_allergens_presence_type CHECK (presence_type IN ('CONTAINS', 'MAY_CONTAIN')),
    CONSTRAINT ck_product_allergens_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_product_allergens_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_product_allergens_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_product_allergens_version_non_negative CHECK (version >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_product_allergens_assignment
    ON product_allergens (product_id, allergen_id, COALESCE(product_variant_id, '00000000-0000-0000-0000-000000000000'))
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS ix_product_allergens_product_id ON product_allergens (product_id);
CREATE INDEX IF NOT EXISTS ix_product_allergens_allergen_id ON product_allergens (allergen_id);

CREATE TABLE IF NOT EXISTS recipes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id UUID NOT NULL REFERENCES products (id),
    product_variant_id UUID NOT NULL REFERENCES product_variants (id),
    yield_quantity NUMERIC(18, 6) NOT NULL,
    yield_unit VARCHAR(50) NOT NULL,
    recipe_version INTEGER NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_recipes_yield_positive CHECK (yield_quantity > 0),
    CONSTRAINT ck_recipes_yield_unit_not_blank CHECK (btrim(yield_unit) <> ''),
    CONSTRAINT ck_recipes_recipe_version_positive CHECK (recipe_version >= 1),
    CONSTRAINT ck_recipes_status_values CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_recipes_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_recipes_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_recipes_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_recipes_version_non_negative CHECK (version >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_recipes_variant_version
    ON recipes (product_variant_id, recipe_version)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS ix_recipes_product_id ON recipes (product_id);

CREATE TABLE IF NOT EXISTS recipe_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    recipe_id UUID NOT NULL REFERENCES recipes (id),
    inventory_item_id UUID NOT NULL,
    quantity NUMERIC(18, 6) NOT NULL,
    unit VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_recipe_lines_quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_recipe_lines_unit_not_blank CHECK (btrim(unit) <> ''),
    CONSTRAINT ck_recipe_lines_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_recipe_lines_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_recipe_lines_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_recipe_lines_version_non_negative CHECK (version >= 0)
);

CREATE INDEX IF NOT EXISTS ix_recipe_lines_recipe_id ON recipe_lines (recipe_id);

INSERT INTO allergens (id, code, name_en, name_ar, status)
VALUES
    ('00000000-0000-0000-0000-00000000a001', 'GLUTEN', 'Gluten', 'الغلوتين', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a002', 'MILK', 'Milk', 'الحليب', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a003', 'EGG', 'Egg', 'البيض', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a004', 'FISH', 'Fish', 'السمك', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a005', 'PEANUT', 'Peanut', 'الفول السوداني', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a006', 'SOY', 'Soy', 'الصويا', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a007', 'SESAME', 'Sesame', 'السمسم', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a008', 'MUSTARD', 'Mustard', 'الخردل', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a009', 'SULPHITES', 'Sulphites', 'الكبريتيت', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a00a', 'CRUSTACEAN', 'Crustacean', 'القشريات', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a00b', 'NUTS', 'Tree nuts', 'المكسرات', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a00c', 'CELERY', 'Celery', 'الكرفس', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a00d', 'LUPIN', 'Lupin', 'الترمس', 'ACTIVE'),
    ('00000000-0000-0000-0000-00000000a00e', 'MOLLUSC', 'Mollusc', 'الرخويات', 'ACTIVE')
ON CONFLICT (code) DO NOTHING;
