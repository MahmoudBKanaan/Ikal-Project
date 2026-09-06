\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
  IF current_database() NOT IN ('ikal_ops_dev', 'ikal_ops_demo') THEN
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

-- Deterministic upserts preserve historical order snapshots and other records
-- that reference catalog rows. Catalog synchronization must never delete those
-- operational records merely because descriptive catalog data changed.

WITH managed_items AS (
  SELECT md5('luqma-catalog-item-' || source_id)::uuid AS id
  FROM luqma_catalog_source
)
UPDATE menu_items item
SET status = 'INACTIVE',
    deleted_at = COALESCE(item.deleted_at, now()),
    deleted_by = COALESCE(item.deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
FROM brands brand
WHERE item.brand_id = brand.id
  AND brand.brand_code = 'LUQMA'
  AND item.id NOT IN (SELECT id FROM managed_items)
  AND (item.status <> 'INACTIVE' OR item.deleted_at IS NULL);

WITH managed_categories AS (
  SELECT md5('luqma-catalog-category-' || lower(category_en))::uuid AS id
  FROM luqma_catalog_source
  GROUP BY category_en
), retired_categories AS (
  SELECT category.id, row_number() OVER (ORDER BY category.id) AS rn
  FROM menu_categories category
  JOIN menus menu ON menu.id = category.menu_id
  JOIN brands brand ON brand.id = menu.brand_id
  WHERE brand.brand_code = 'LUQMA'
    AND category.id NOT IN (SELECT id FROM managed_categories)
)
UPDATE menu_categories category
SET sort_order = 100000 + retired.rn,
    status = 'INACTIVE',
    deleted_at = COALESCE(category.deleted_at, now()),
    deleted_by = COALESCE(category.deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
FROM retired_categories retired
WHERE category.id = retired.id;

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
FROM category_source CROSS JOIN luqma_menu menu
ON CONFLICT (id) DO UPDATE SET
  menu_id = EXCLUDED.menu_id,
  name_en = EXCLUDED.name_en,
  name_ar = EXCLUDED.name_ar,
  sort_order = EXCLUDED.sort_order,
  status = 'ACTIVE',
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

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
  normalized_search_text, calories_kcal, kitchen_routing_key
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
       source.calories_kcal, 'GENERAL'
FROM luqma_catalog_source source CROSS JOIN context
ON CONFLICT (id) DO UPDATE SET
  menu_id = EXCLUDED.menu_id,
  menu_category_id = EXCLUDED.menu_category_id,
  display_name_en = EXCLUDED.display_name_en,
  display_name_ar = EXCLUDED.display_name_ar,
  description_en = EXCLUDED.description_en,
  description_ar = EXCLUDED.description_ar,
  image_file_id = EXCLUDED.image_file_id,
  estimated_prep_minutes = EXCLUDED.estimated_prep_minutes,
  preparation_station = EXCLUDED.preparation_station,
  status = 'ACTIVE',
  normalized_search_text = EXCLUDED.normalized_search_text,
  calories_kcal = EXCLUDED.calories_kcal,
  kitchen_routing_key = EXCLUDED.kitchen_routing_key,
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

WITH context AS (
  SELECT o.id AS outlet_id
  FROM outlets o
  JOIN brands b ON b.id = o.brand_id
  WHERE b.brand_code = 'LUQMA' AND o.status = 'ACTIVE' AND o.deleted_at IS NULL
  ORDER BY o.is_default DESC, o.created_at
  LIMIT 1
), channels AS (
  SELECT id, code
  FROM sales_channels
  WHERE code IN ('IKAL_APP', 'IN_BRANCH')
    AND status = 'ACTIVE'
    AND deleted_at IS NULL
)
INSERT INTO menu_item_prices (
  id, menu_item_id, outlet_id, sales_channel_id, price, currency,
  tax_included, valid_from, valid_to, status
)
SELECT CASE WHEN channel.code = 'IKAL_APP'
         THEN md5('luqma-catalog-price-' || source.source_id)::uuid
         ELSE md5('luqma-catalog-price-' || source.source_id || '-' || lower(channel.code))::uuid
       END,
       md5('luqma-catalog-item-' || source.source_id)::uuid,
       context.outlet_id, channel.id, source.price_sar,
       'SAR', false, CURRENT_DATE, NULL, 'ACTIVE'
FROM luqma_catalog_source source CROSS JOIN context CROSS JOIN channels channel
ON CONFLICT (id) DO UPDATE SET
  outlet_id = EXCLUDED.outlet_id,
  sales_channel_id = EXCLUDED.sales_channel_id,
  price = EXCLUDED.price,
  currency = EXCLUDED.currency,
  tax_included = EXCLUDED.tax_included,
  valid_from = EXCLUDED.valid_from,
  valid_to = NULL,
  status = 'ACTIVE',
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

WITH outlet AS (
  SELECT o.id, k.id AS kitchen_id
  FROM outlets o JOIN brands b ON b.id = o.brand_id
  JOIN kitchens k ON k.outlet_id = o.id
  WHERE b.brand_code = 'LUQMA' AND o.status = 'ACTIVE' AND o.deleted_at IS NULL
    AND k.status = 'ACTIVE' AND k.deleted_at IS NULL
  ORDER BY o.is_default DESC, o.created_at
  LIMIT 1
)
INSERT INTO branch_availabilities (
  id, menu_item_id, outlet_id, kitchen_id, available,
  unavailable_reason_en, unavailable_reason_ar
)
SELECT md5('luqma-catalog-availability-' || source.source_id)::uuid,
       md5('luqma-catalog-item-' || source.source_id)::uuid,
       outlet.id, outlet.kitchen_id, true, NULL, NULL
FROM luqma_catalog_source source CROSS JOIN outlet
ON CONFLICT (menu_item_id, outlet_id) DO UPDATE SET
  kitchen_id = EXCLUDED.kitchen_id,
  available = true,
  unavailable_reason_en = NULL,
  unavailable_reason_ar = NULL,
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

DO $$
DECLARE
  inserted_count INTEGER;
BEGIN
  SELECT count(*) INTO inserted_count
  FROM menu_items mi JOIN brands b ON b.id = mi.brand_id
  WHERE b.brand_code = 'LUQMA'
    AND mi.id IN (SELECT md5('luqma-catalog-item-' || source_id)::uuid FROM luqma_catalog_source)
    AND mi.status = 'ACTIVE' AND mi.deleted_at IS NULL;
  IF inserted_count <> 73 THEN
    RAISE EXCEPTION 'Luqma catalog validation failed: expected 73 active items, found %', inserted_count;
  END IF;
END $$;

COMMIT;
