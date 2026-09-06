\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
  IF current_database() NOT IN ('ikal_ops_dev', 'ikal_ops_demo') THEN
    RAISE EXCEPTION 'Refusing to replace Luqma offers outside ikal_ops_dev (current: %)', current_database();
  END IF;
  IF (SELECT count(*) FROM menu_items item JOIN brands brand ON brand.id = item.brand_id
      WHERE brand.brand_code = 'LUQMA' AND item.status = 'ACTIVE' AND item.deleted_at IS NULL) <> 73 THEN
    RAISE EXCEPTION 'The canonical 73-item Luqma catalog must be loaded before its offers';
  END IF;
END $$;

CREATE TEMP TABLE luqma_offer_source (
  source_id INTEGER PRIMARY KEY,
  code VARCHAR(80) NOT NULL UNIQUE,
  title_en VARCHAR(255) NOT NULL,
  title_ar VARCHAR(255) NOT NULL,
  description_en TEXT NOT NULL,
  description_ar TEXT NOT NULL,
  fixed_price NUMERIC(19,4) NOT NULL CHECK (fixed_price > 0),
  sort_order INTEGER NOT NULL UNIQUE
) ON COMMIT DROP;

INSERT INTO luqma_offer_source VALUES
  (1,  'HOT_COFFEE_8',       'Hot Coffee Offer',       'عرض قهوة اليوم',       'Hot coffee for SAR 8.',       'استمتع بقهوة اليوم بسعر 8 ر.س.',       8.0000, 0),
  (13, 'SPANISH_LATTE_14',   'Spanish Latte Offer',    'عرض الإسبانيش لاتيه',  'Spanish latte for SAR 14.',   'استمتع بالإسبانيش لاتيه بسعر 14 ر.س.', 14.0000, 1),
  (23, 'CLUB_SANDWICH_21',   'Club Sandwich Offer',    'عرض كلوب ساندوتش',     'Club sandwich for SAR 21.',   'استمتع بكلوب ساندوتش بسعر 21 ر.س.',     21.0000, 2),
  (25, 'MEAT_BURGER_24',     'Meat Burger Offer',      'عرض برجر اللحم',       'Meat burger for SAR 24.',     'استمتع ببرجر اللحم بسعر 24 ر.س.',       24.0000, 3),
  (26, 'CHICKEN_BURGER_22',  'Chicken Burger Offer',   'عرض برجر الدجاج',      'Chicken burger for SAR 22.',  'استمتع ببرجر الدجاج بسعر 22 ر.س.',      22.0000, 4),
  (33, 'TIRAMISU_22',        'Tiramisu Offer',         'عرض التيراميسو',       'Tiramisu for SAR 22.',        'استمتع بالتيراميسو بسعر 22 ر.س.',       22.0000, 5),
  (45, 'CAESAR_SALAD_20',    'Caesar Salad Offer',     'عرض سلطة سيزر',        'Caesar salad for SAR 20.',    'استمتع بسلطة سيزر بسعر 20 ر.س.',        20.0000, 6),
  (58, 'MIXED_GRILL_69',     'Mixed Grill Offer',      'عرض المشاوي المشكلة',  'Mixed grill for SAR 69.',     'استمتع بالمشاوي المشكلة بسعر 69 ر.س.',  69.0000, 7),
  (63, 'CHICKEN_BIRYANI_30', 'Chicken Biryani Offer',  'عرض برياني الدجاج',    'Chicken biryani for SAR 30.', 'استمتع ببرياني الدجاج بسعر 30 ر.س.',    30.0000, 8),
  (70, 'MARGHERITA_23',      'Margherita Pizza Offer', 'عرض بيتزا مارغاريتا',  'Margherita pizza for SAR 23.','استمتع ببيتزا مارغاريتا بسعر 23 ر.س.', 23.0000, 9);

DO $$
DECLARE invalid_count INTEGER;
BEGIN
  SELECT count(*) INTO invalid_count
  FROM luqma_offer_source source
  LEFT JOIN menu_items item
    ON item.id = md5('luqma-catalog-item-' || source.source_id)::uuid
   AND item.status = 'ACTIVE' AND item.deleted_at IS NULL
  WHERE item.id IS NULL OR NOT EXISTS (
    SELECT 1
    FROM menu_item_prices price
    JOIN sales_channels channel ON channel.id = price.sales_channel_id
    WHERE price.menu_item_id = item.id AND price.status = 'ACTIVE'
      AND channel.code = 'IKAL_APP' AND channel.status = 'ACTIVE' AND channel.deleted_at IS NULL
      AND price.valid_from <= CURRENT_DATE AND (price.valid_to IS NULL OR price.valid_to >= CURRENT_DATE)
      AND source.fixed_price < price.price
  );
  IF invalid_count <> 0 THEN
    RAISE EXCEPTION '% offer rows do not map to a real active catalog item with a lower valid offer price', invalid_count;
  END IF;
END $$;

-- The Offers page intentionally exposes exactly these ten item-backed offers.
UPDATE public_offers offer
SET status = 'ARCHIVED', updated_at = now(), version = offer.version + 1
FROM brands brand
WHERE offer.brand_id = brand.id AND brand.brand_code = 'LUQMA'
  AND offer.status = 'PUBLISHED'
  AND offer.code NOT IN (SELECT code FROM luqma_offer_source);

WITH context AS (
  SELECT brand.id AS brand_id, brand.ikal_company_id, channel.id AS sales_channel_id
  FROM brands brand CROSS JOIN sales_channels channel
  WHERE brand.brand_code = 'LUQMA' AND brand.status = 'ACTIVE' AND brand.deleted_at IS NULL
    AND channel.code = 'IKAL_APP' AND channel.status = 'ACTIVE' AND channel.deleted_at IS NULL
  LIMIT 1
)
INSERT INTO public_offers (
  id, ikal_company_id, brand_id, code, title_en, title_ar,
  description_en, description_ar, terms_en, terms_ar,
  promotional_price, currency, menu_item_id, image_url,
  starts_at, ends_at, status, sort_order, discount_type, discount_value,
  minimum_subtotal, priority, combinable, automatic_apply, sales_channel_id,
  per_customer_limit, total_redemption_limit
)
SELECT md5('luqma-catalog-offer-' || source.source_id)::uuid,
       context.ikal_company_id, context.brand_id, source.code,
       source.title_en, source.title_ar, source.description_en, source.description_ar,
       'Valid only on the named catalog item. Cannot be combined with another offer.',
       'صالح فقط على صنف القائمة المذكور. لا يمكن جمعه مع عرض آخر.',
       source.fixed_price, 'SAR', md5('luqma-catalog-item-' || source.source_id)::uuid,
       '/catalog/v1/luqma/thumbs/640/' || lpad(source.source_id::text, 2, '0') || '.webp',
       TIMESTAMPTZ '2026-01-01 00:00:00+03', NULL, 'PUBLISHED', source.sort_order,
       'FIXED_ITEM_PRICE', source.fixed_price, 0, 100 + source.sort_order,
       FALSE, FALSE, context.sales_channel_id, NULL, NULL
FROM luqma_offer_source source CROSS JOIN context
ON CONFLICT (brand_id, code) DO UPDATE SET
  title_en = EXCLUDED.title_en, title_ar = EXCLUDED.title_ar,
  description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar,
  terms_en = EXCLUDED.terms_en, terms_ar = EXCLUDED.terms_ar,
  promotional_price = EXCLUDED.promotional_price, currency = EXCLUDED.currency,
  menu_item_id = EXCLUDED.menu_item_id, image_url = EXCLUDED.image_url,
  starts_at = EXCLUDED.starts_at, ends_at = EXCLUDED.ends_at,
  status = EXCLUDED.status, sort_order = EXCLUDED.sort_order,
  discount_type = EXCLUDED.discount_type, discount_value = EXCLUDED.discount_value,
  minimum_subtotal = EXCLUDED.minimum_subtotal, priority = EXCLUDED.priority,
  combinable = EXCLUDED.combinable, automatic_apply = EXCLUDED.automatic_apply,
  sales_channel_id = EXCLUDED.sales_channel_id,
  per_customer_limit = EXCLUDED.per_customer_limit,
  total_redemption_limit = EXCLUDED.total_redemption_limit,
  deleted_at = NULL, updated_at = now(), version = public_offers.version + 1;

-- The multi-item relation is authoritative for both the public app and order
-- pricing. Keep it in sync with the compatibility menu_item_id updated above;
-- otherwise a catalog refresh can leave offers pointing at superseded items.
DELETE FROM promotion_menu_items target
USING public_offers offer, brands brand, luqma_offer_source source
WHERE target.promotion_id = offer.id
  AND offer.brand_id = brand.id
  AND brand.brand_code = 'LUQMA'
  AND offer.code = source.code;

INSERT INTO promotion_menu_items (promotion_id, menu_item_id, sort_order)
SELECT offer.id, offer.menu_item_id, 0
FROM public_offers offer
JOIN brands brand ON brand.id = offer.brand_id
JOIN luqma_offer_source source ON source.code = offer.code
WHERE brand.brand_code = 'LUQMA'
  AND offer.status = 'PUBLISHED'
  AND offer.deleted_at IS NULL;

DO $$
DECLARE published_count INTEGER; distinct_item_count INTEGER; invalid_count INTEGER;
BEGIN
  SELECT count(*), count(DISTINCT offer.menu_item_id)
    INTO published_count, distinct_item_count
  FROM public_offers offer JOIN brands brand ON brand.id = offer.brand_id
  WHERE brand.brand_code = 'LUQMA' AND offer.status = 'PUBLISHED' AND offer.deleted_at IS NULL
    AND offer.starts_at <= now() AND (offer.ends_at IS NULL OR offer.ends_at > now());

  SELECT count(*) INTO invalid_count
  FROM public_offers offer
  JOIN brands brand ON brand.id = offer.brand_id
  LEFT JOIN menu_items item ON item.id = offer.menu_item_id AND item.brand_id = brand.id
  WHERE brand.brand_code = 'LUQMA' AND offer.status = 'PUBLISHED' AND offer.deleted_at IS NULL
    AND (item.id IS NULL OR offer.discount_type <> 'FIXED_ITEM_PRICE'
      OR offer.discount_value IS NULL OR offer.promotional_price <> offer.discount_value
      OR (SELECT count(*) FROM promotion_menu_items target
          WHERE target.promotion_id = offer.id) <> 1
      OR NOT EXISTS (SELECT 1 FROM promotion_menu_items target
          WHERE target.promotion_id = offer.id AND target.menu_item_id = offer.menu_item_id));

  IF published_count <> 10 OR distinct_item_count <> 10 OR invalid_count <> 0 THEN
    RAISE EXCEPTION 'Offer validation failed: published %, distinct items %, invalid %',
      published_count, distinct_item_count, invalid_count;
  END IF;
END $$;

COMMIT;
