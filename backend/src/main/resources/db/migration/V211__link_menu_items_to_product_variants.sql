ALTER TABLE menu_items
    ADD COLUMN IF NOT EXISTS product_variant_id UUID;

ALTER TABLE menu_items
    ADD CONSTRAINT fk_menu_items_product_variant
    FOREIGN KEY (product_variant_id) REFERENCES product_variants (id);

CREATE INDEX IF NOT EXISTS ix_menu_items_product_variant_id
    ON menu_items (product_variant_id)
    WHERE deleted_at IS NULL;

ALTER TABLE menu_items
    ADD CONSTRAINT ck_menu_items_variant_requires_product
    CHECK (product_variant_id IS NULL OR product_id IS NOT NULL);
