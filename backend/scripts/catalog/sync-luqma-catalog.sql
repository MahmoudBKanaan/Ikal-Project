\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
  IF current_database() <> 'ikal_ops_dev' THEN
    RAISE EXCEPTION 'Refusing to replace the Luqma catalog outside ikal_ops_dev (current: %)', current_database();
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM brands WHERE brand_code = 'LUQMA' AND deleted_at IS NULL
  ) THEN
    RAISE EXCEPTION 'The active LUQMA brand is required';
  END IF;
END $$;

CREATE TEMP TABLE luqma_catalog_source (
  source_id INTEGER PRIMARY KEY,
  category_en VARCHAR(255) NOT NULL,
  category_ar VARCHAR(255) NOT NULL,
  name_ar VARCHAR(255) NOT NULL,
  name_en VARCHAR(255) NOT NULL,
  price_sar NUMERIC(19, 4) NOT NULL CHECK (price_sar >= 0),
  calories_kcal INTEGER NOT NULL CHECK (calories_kcal >= 0),
  image_path VARCHAR(255) NOT NULL
) ON COMMIT DROP;

COPY luqma_catalog_source FROM '/tmp/ikal-luqma-items.csv'
WITH (FORMAT csv, HEADER true, ENCODING 'UTF8');

DO $$
DECLARE
  source_count INTEGER;
  image_count INTEGER;
BEGIN
  SELECT count(*) INTO source_count FROM luqma_catalog_source;
  SELECT count(DISTINCT image_path) INTO image_count FROM luqma_catalog_source;
  IF source_count <> 73 OR image_count <> 73 THEN
    RAISE EXCEPTION 'Expected 73 catalog rows and 73 distinct images; found % rows and % images', source_count, image_count;
  END IF;
END $$;

-- Delete dependent local fixture data before replacing the Luqma menu items.
-- Temporarily detach item-specific offers. Their stable offer records (and any
-- order snapshots that reference them) are preserved; the companion offer sync
-- reattaches them to the deterministic item UUIDs after this transaction.
UPDATE public_offers offer
SET menu_item_id = NULL,
    discount_type = NULL,
    discount_value = NULL,
    updated_at = now(),
    version = version + 1
FROM brands brand
WHERE offer.brand_id = brand.id
  AND brand.brand_code = 'LUQMA'
  AND offer.menu_item_id IS NOT NULL;

DELETE FROM order_item_modifiers oim
USING order_items oi, menu_items mi, brands b
WHERE oim.order_item_id = oi.id AND oi.menu_item_id = mi.id
  AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM order_items oi USING menu_items mi, brands b
WHERE oi.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM customer_comments value USING menu_items mi, brands b
WHERE value.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM customer_ratings value USING menu_items mi, brands b
WHERE value.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM combo_choices value USING menu_items mi, brands b
WHERE value.component_menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM combo_choices value USING combo_groups combo, menu_items mi, brands b
WHERE value.combo_group_id = combo.id AND combo.menu_item_id = mi.id
  AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM combo_groups value USING menu_items mi, brands b
WHERE value.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM menu_item_clarifications value USING menu_items mi, brands b
WHERE (value.source_menu_item_id = mi.id OR value.target_menu_item_id = mi.id)
  AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM item_specification_options value USING item_specifications specification, menu_items mi, brands b
WHERE value.specification_id = specification.id AND specification.menu_item_id = mi.id
  AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM item_specifications value USING menu_items mi, brands b
WHERE value.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM menu_item_modifier_groups value USING menu_items mi, brands b
WHERE value.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM branch_availabilities value USING menu_items mi, brands b
WHERE value.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM menu_item_prices value USING menu_items mi, brands b
WHERE value.menu_item_id = mi.id AND mi.brand_id = b.id AND b.brand_code = 'LUQMA';
DELETE FROM menu_items value USING brands b
WHERE value.brand_id = b.id AND b.brand_code = 'LUQMA';

WITH luqma_menu AS (
  SELECT m.id
  FROM menus m JOIN brands b ON b.id = m.brand_id
  WHERE b.brand_code = 'LUQMA' AND m.deleted_at IS NULL
  ORDER BY m.created_at
  LIMIT 1
)
DELETE FROM menu_categories category
USING luqma_menu menu
WHERE category.menu_id = menu.id;

WITH category_source AS (
  SELECT category_en, category_ar, min(source_id) AS sort_order
  FROM luqma_catalog_source
  GROUP BY category_en, category_ar
), luqma_menu AS (
  SELECT m.id
  FROM menus m JOIN brands b ON b.id = m.brand_id
  WHERE b.brand_code = 'LUQMA' AND m.deleted_at IS NULL
  ORDER BY m.created_at
  LIMIT 1
)
INSERT INTO menu_categories (id, menu_id, name_en, name_ar, sort_order, status)
SELECT md5('luqma-catalog-category-' || lower(category_en))::uuid,
       menu.id, category_en, category_ar, sort_order, 'ACTIVE'
FROM category_source CROSS JOIN luqma_menu menu;

WITH context AS (
  SELECT b.id AS brand_id, b.ikal_company_id, m.id AS menu_id
  FROM brands b JOIN menus m ON m.brand_id = b.id
  WHERE b.brand_code = 'LUQMA' AND b.deleted_at IS NULL AND m.deleted_at IS NULL
  ORDER BY m.created_at
  LIMIT 1
)
INSERT INTO menu_items (
  id, ikal_company_id, brand_id, menu_id, menu_category_id,
  display_name_en, display_name_ar, description_en, description_ar,
  image_file_id, estimated_prep_minutes, preparation_station, status,
  normalized_search_text, calories_kcal
)
SELECT md5('luqma-catalog-item-' || source.source_id)::uuid,
       context.ikal_company_id, context.brand_id, context.menu_id,
       md5('luqma-catalog-category-' || lower(source.category_en))::uuid,
       source.name_en, source.name_ar,
       source.name_en || ' from the Luqma menu.',
       source.name_ar || ' من قائمة لقمة.',
       source.image_path,
       CASE
         WHEN source.category_en IN ('Drinks', 'Juice') THEN 5
         WHEN source.category_en = 'Desserts' THEN 8
         WHEN source.category_en = 'Grilled' THEN 20
         ELSE 15
       END,
       CASE
         WHEN source.category_en IN ('Drinks', 'Juice') THEN 'BEVERAGE'
         WHEN source.category_en = 'Desserts' THEN 'DESSERT'
         WHEN source.category_en = 'Grilled' THEN 'GRILL'
         ELSE 'PREP'
       END,
       'ACTIVE', lower(source.name_en || ' ' || source.name_ar || ' ' || source.category_en || ' ' || source.category_ar),
       source.calories_kcal
FROM luqma_catalog_source source CROSS JOIN context;

WITH context AS (
  SELECT o.id AS outlet_id, sc.id AS sales_channel_id
  FROM outlets o
  JOIN brands b ON b.id = o.brand_id
  CROSS JOIN sales_channels sc
  WHERE b.brand_code = 'LUQMA' AND o.status = 'ACTIVE' AND o.deleted_at IS NULL
    AND sc.code = 'IKAL_APP' AND sc.status = 'ACTIVE' AND sc.deleted_at IS NULL
  ORDER BY o.is_default DESC, o.created_at
  LIMIT 1
)
INSERT INTO menu_item_prices (
  id, menu_item_id, outlet_id, sales_channel_id, price, currency,
  tax_included, valid_from, valid_to, status
)
SELECT md5('luqma-catalog-price-' || source.source_id)::uuid,
       md5('luqma-catalog-item-' || source.source_id)::uuid,
       context.outlet_id, context.sales_channel_id, source.price_sar,
       'SAR', false, CURRENT_DATE, NULL, 'ACTIVE'
FROM luqma_catalog_source source CROSS JOIN context;

WITH outlet AS (
  SELECT o.id
  FROM outlets o JOIN brands b ON b.id = o.brand_id
  WHERE b.brand_code = 'LUQMA' AND o.status = 'ACTIVE' AND o.deleted_at IS NULL
  ORDER BY o.is_default DESC, o.created_at
  LIMIT 1
)
INSERT INTO branch_availabilities (
  id, menu_item_id, outlet_id, available,
  unavailable_reason_en, unavailable_reason_ar
)
SELECT md5('luqma-catalog-availability-' || source.source_id)::uuid,
       md5('luqma-catalog-item-' || source.source_id)::uuid,
       outlet.id, true, NULL, NULL
FROM luqma_catalog_source source CROSS JOIN outlet;

DO $$
DECLARE
  inserted_count INTEGER;
BEGIN
  SELECT count(*) INTO inserted_count
  FROM menu_items mi JOIN brands b ON b.id = mi.brand_id
  WHERE b.brand_code = 'LUQMA' AND mi.status = 'ACTIVE' AND mi.deleted_at IS NULL;
  IF inserted_count <> 73 THEN
    RAISE EXCEPTION 'Luqma catalog validation failed: expected 73 active items, found %', inserted_count;
  END IF;
END $$;

COMMIT;
