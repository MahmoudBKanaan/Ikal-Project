-- Complete synthetic dataset for the disposable IFM Dev database.
-- This extension is repeatable and must never run against any other database.
\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
  IF current_database() NOT IN ('ikal_ops_dev', 'ikal_ops', 'ikal_ops_demo') THEN
    RAISE EXCEPTION 'Refusing to seed non-Dev database: %', current_database();
  END IF;
END $$;

-- Public SPA brand edge cases. These rows are synthetic, deterministic, and Dev-only.
INSERT INTO brands (
  id, ikal_company_id, legal_entity_id, name_en, name_ar, brand_code, brand_type, positioning,
  description_en, description_ar, status, normalized_search_text,
  created_at, updated_at, version
) VALUES
 (md5('dev-brand-no-media')::uuid, '00000000-0000-0000-0000-000000000001', md5('dev-legal-LUQMA')::uuid,
  'Development No Media', 'علامة تجريبية بلا وسائط', 'DEVNOMEDIA', 'RESTAURANT', 'CORE',
  'Synthetic active brand with an active menu and no media reference.',
  'علامة اصطناعية نشطة بقائمة نشطة ومن دون مرجع وسائط.', 'ACTIVE',
  'development no media علامة تجريبية بلا وسائط', now(), now(), 0),
 (md5('dev-brand-no-menu')::uuid, '00000000-0000-0000-0000-000000000001', md5('dev-legal-LUQMA')::uuid,
  'Development No Menu', 'علامة تجريبية بلا قائمة', 'DEVNOMENU', 'RESTAURANT', 'CORE',
  'Synthetic active brand intentionally without a menu preview.',
  'علامة اصطناعية نشطة من دون معاينة قائمة عمداً.', 'ACTIVE',
  'development no menu علامة تجريبية بلا قائمة', now(), now(), 0),
 (md5('dev-brand-inactive')::uuid, '00000000-0000-0000-0000-000000000001', md5('dev-legal-LUQMA')::uuid,
  'Development Inactive', 'علامة تجريبية غير نشطة', 'DEVINACTIVE', 'RESTAURANT', 'CORE',
  'Synthetic inactive brand for non-enumerating public behavior.',
  'علامة اصطناعية غير نشطة لاختبار السلوك العام غير الكاشف.', 'INACTIVE',
  'development inactive علامة تجريبية غير نشطة', now(), now(), 0)
ON CONFLICT (id) DO UPDATE SET
 legal_entity_id = EXCLUDED.legal_entity_id,
 name_en = EXCLUDED.name_en, name_ar = EXCLUDED.name_ar,
 brand_type = EXCLUDED.brand_type, positioning = EXCLUDED.positioning,
 description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar,
 status = EXCLUDED.status, normalized_search_text = EXCLUDED.normalized_search_text,
 deleted_at = NULL, deleted_by = NULL, updated_at = now();

INSERT INTO brand_contact_profiles (
  id, ikal_company_id, brand_id, phone, email,
  google_maps_url, instagram_url, tiktok_url, snapchat_url
)
SELECT
  md5('brand-contact-' || b.brand_code)::uuid,
  b.ikal_company_id,
  b.id,
  CASE b.brand_code
    WHEN 'LUQMA' THEN '+966172268400'
    WHEN 'SHHALA' THEN '+966172268101'
    WHEN 'SHABAB' THEN '+966172268102'
    WHEN 'CHEESYPAL' THEN '+966172268103'
  END,
  'hello.' || lower(b.brand_code) || '@ikal.sa',
  'https://www.google.com/maps/search/?api=1&query='
    || replace(b.name_en, '’', '') || '+Abha+18.216667,42.505278',
  'https://www.instagram.com/' || lower(b.brand_code) || '.ikal',
  'https://www.tiktok.com/@' || lower(b.brand_code) || '.ikal',
  'https://www.snapchat.com/add/' || lower(b.brand_code) || '.ikal'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
  AND b.deleted_at IS NULL
ON CONFLICT (id) DO UPDATE SET
  phone = EXCLUDED.phone,
  email = EXCLUDED.email,
  google_maps_url = EXCLUDED.google_maps_url,
  instagram_url = EXCLUDED.instagram_url,
  tiktok_url = EXCLUDED.tiktok_url,
  snapchat_url = EXCLUDED.snapchat_url,
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

-- Menu preview exists only through the actual backend menu tables/public projection.
-- DEVNOMEDIA deliberately has no banner or image reference; DEVNOMENU has no menu row.
INSERT INTO menus (id, brand_id, name_en, name_ar, status, created_at, updated_at, version)
VALUES (md5('dev-menu-no-media')::uuid, md5('dev-brand-no-media')::uuid,
        'Development menu without media', 'قائمة تجريبية بلا وسائط',
        'ACTIVE', now(), now(), 0)
ON CONFLICT (id) DO UPDATE SET
 name_en = EXCLUDED.name_en, name_ar = EXCLUDED.name_ar, status = EXCLUDED.status,
 deleted_at = NULL, deleted_by = NULL, updated_at = now();

-- Complete the scope hierarchy used by selectors and cross-scope authorization.
INSERT INTO access_scopes (id, ikal_company_id, scope_type, scope_id, name_en, name_ar, created_at, updated_at, version)
SELECT md5('dev-scope-' || x.scope_type || '-' || x.scope_id)::uuid,
       '00000000-0000-0000-0000-000000000001'::uuid, x.scope_type, x.scope_id::uuid,
       x.name_en, x.name_ar, now(), now(), 0
FROM (
  SELECT 'LEGAL_ENTITY', id::text, legal_name_en, legal_name_ar FROM legal_entities WHERE deleted_at IS NULL
  UNION ALL SELECT 'BRAND', id::text, name_en, name_ar FROM brands WHERE deleted_at IS NULL
  UNION ALL SELECT 'OUTLET', id::text, name_en, name_ar FROM outlets WHERE deleted_at IS NULL
  UNION ALL SELECT 'KITCHEN', id::text, name_en, name_ar FROM kitchens WHERE deleted_at IS NULL
) AS x(scope_type, scope_id, name_en, name_ar)
ON CONFLICT (id) DO NOTHING;

INSERT INTO user_access_scopes (id, user_id, access_scope_id, created_at, updated_at, version)
SELECT md5('dev-admin-access-' || s.id)::uuid, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
       s.id, now(), now(), 0
FROM access_scopes s
WHERE s.ikal_company_id = '00000000-0000-0000-0000-000000000001' AND s.deleted_at IS NULL
ON CONFLICT (user_id, access_scope_id) DO NOTHING;

-- Product catalogue and variants.
INSERT INTO product_categories (id, ikal_company_id, name_en, name_ar, status, created_at, updated_at, version) VALUES
 (md5('dev-product-category-food')::uuid, '00000000-0000-0000-0000-000000000001', 'Food ingredients', 'مكونات الطعام', 'ACTIVE', now(), now(), 0),
 (md5('dev-product-category-packaging')::uuid, '00000000-0000-0000-0000-000000000001', 'Packaging', 'التغليف', 'ACTIVE', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO products (id, ikal_company_id, product_category_id, name_en, name_ar, product_type, base_unit, status, description_en, description_ar, created_at, updated_at, version) VALUES
 (md5('dev-product-chicken')::uuid, '00000000-0000-0000-0000-000000000001', md5('dev-product-category-food')::uuid, 'Chicken fillet', 'فيليه دجاج', 'RAW_MATERIAL', 'kg', 'ACTIVE', 'Synthetic test ingredient', 'مكون اختباري اصطناعي', now(), now(), 0),
 (md5('dev-product-meal')::uuid, '00000000-0000-0000-0000-000000000001', md5('dev-product-category-food')::uuid, 'Prepared meal', 'وجبة جاهزة', 'FINISHED_GOOD', 'each', 'ACTIVE', 'Synthetic finished product', 'منتج نهائي اصطناعي', now(), now(), 0),
 (md5('dev-product-box')::uuid, '00000000-0000-0000-0000-000000000001', md5('dev-product-category-packaging')::uuid, 'Meal box', 'علبة وجبة', 'PACKAGING', 'each', 'INACTIVE', NULL, NULL, now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO product_variants (id, product_id, name_en, name_ar, sku, status, created_at, updated_at, version) VALUES
 (md5('dev-variant-chicken-small')::uuid, md5('dev-product-chicken')::uuid, 'Small pack', 'عبوة صغيرة', 'DEV-CHK-S', 'ACTIVE', now(), now(), 0),
 (md5('dev-variant-chicken-large')::uuid, md5('dev-product-chicken')::uuid, 'Large pack', 'عبوة كبيرة', 'DEV-CHK-L', 'ACTIVE', now(), now(), 0),
 (md5('dev-variant-meal-standard')::uuid, md5('dev-product-meal')::uuid, 'Standard', 'قياسي', 'DEV-MEAL-STD', 'ACTIVE', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

-- Menu modifiers, specifications, combos, availability, and clarification.
INSERT INTO modifier_groups (id, brand_id, name_en, name_ar, required, min_selections, max_selections, status, created_at, updated_at, version)
SELECT md5('dev-modifier-group-sauce')::uuid, id, 'Sauce choice', 'اختيار الصلصة', false, 0, 2, 'ACTIVE', now(), now(), 0
FROM brands ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO modifiers (id, modifier_group_id, name_en, name_ar, price_delta, status, created_at, updated_at, version) VALUES
 (md5('dev-modifier-garlic')::uuid, md5('dev-modifier-group-sauce')::uuid, 'Garlic sauce', 'صلصة الثوم', 2.00, 'ACTIVE', now(), now(), 0),
 (md5('dev-modifier-spicy')::uuid, md5('dev-modifier-group-sauce')::uuid, 'Spicy sauce', 'صلصة حارة', 1.50, 'ACTIVE', now(), now(), 0),
 (md5('dev-modifier-retired')::uuid, md5('dev-modifier-group-sauce')::uuid, 'Retired sauce', 'صلصة متوقفة', 0, 'INACTIVE', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO menu_item_modifier_groups (id, menu_item_id, modifier_group_id, sort_order, created_at, updated_at, version)
SELECT md5('dev-item-modifier-link')::uuid, id, md5('dev-modifier-group-sauce')::uuid, 0, now(), now(), 0
FROM menu_items ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO item_specifications (id, menu_item_id, name_en, name_ar, type, required, created_at, updated_at, version)
SELECT md5('dev-item-spec-size')::uuid, id, 'Size', 'الحجم', 'SIZE', true, now(), now(), 0
FROM menu_items ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO item_specification_options (id, specification_id, name_en, name_ar, price_delta, sort_order, default_option, created_at, updated_at, version) VALUES
 (md5('dev-item-spec-small')::uuid, md5('dev-item-spec-size')::uuid, 'Small', 'صغير', 0, 0, true, now(), now(), 0),
 (md5('dev-item-spec-large')::uuid, md5('dev-item-spec-size')::uuid, 'Large', 'كبير', 8.00, 1, false, now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO combo_groups (id, menu_item_id, name_en, name_ar, required, min_selections, max_selections, sort_order, created_at, updated_at, version)
SELECT md5('dev-combo-group-side')::uuid, id, 'Choose a side', 'اختر طبقاً جانبياً', true, 1, 1, 0, now(), now(), 0
FROM menu_items ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO combo_choices (id, combo_group_id, component_menu_item_id, quantity, price_delta, sort_order, default_choice, created_at, updated_at, version)
SELECT md5('dev-combo-choice')::uuid, md5('dev-combo-group-side')::uuid, id, 1, 0, 0, true, now(), now(), 0
FROM menu_items ORDER BY id OFFSET 1 LIMIT 1 ON CONFLICT (id) DO NOTHING;

WITH selected_items AS (
  SELECT id, brand_id, row_number() OVER (ORDER BY id) AS rn
  FROM menu_items
  WHERE deleted_at IS NULL
  ORDER BY id
  LIMIT 4
)
INSERT INTO branch_availabilities (
  id, menu_item_id, outlet_id, kitchen_id, available,
  unavailable_reason_en, unavailable_reason_ar, created_at, updated_at, version
)
SELECT md5('dev-availability-' || m.id || '-' || location.outlet_id)::uuid,
       m.id, location.outlet_id,
       CASE WHEN m.rn % 2 = 0 THEN location.kitchen_id END,
       (m.rn % 2 = 0),
       CASE WHEN m.rn % 2 = 0 THEN NULL ELSE 'Temporarily unavailable' END,
       CASE WHEN m.rn % 2 = 0 THEN NULL ELSE 'غير متوفر مؤقتاً' END,
       now(), now(), 0
FROM selected_items m
JOIN LATERAL (
  SELECT o.id AS outlet_id, k.id AS kitchen_id
  FROM outlets o
  JOIN kitchens k ON k.outlet_id = o.id
  WHERE o.brand_id = m.brand_id
    AND o.deleted_at IS NULL
    AND k.status = 'ACTIVE'
    AND k.deleted_at IS NULL
  ORDER BY o.id, k.id
  LIMIT 1
) location ON true
ON CONFLICT (menu_item_id, outlet_id) DO UPDATE SET
  kitchen_id = EXCLUDED.kitchen_id,
  available = EXCLUDED.available,
  unavailable_reason_en = EXCLUDED.unavailable_reason_en,
  unavailable_reason_ar = EXCLUDED.unavailable_reason_ar,
  deleted_at = NULL, deleted_by = NULL, updated_at = now();

INSERT INTO menu_item_clarifications (id, source_menu_item_id, target_menu_item_id, clarification_type, reason, created_at, updated_at, version)
SELECT md5('dev-item-clarification')::uuid, min(id::text)::uuid, max(id::text)::uuid, 'ALIAS', 'Synthetic alias used to test clarification workflows', now(), now(), 0
FROM (SELECT id FROM menu_items ORDER BY id LIMIT 2) x HAVING count(*) = 2
ON CONFLICT (id) DO NOTHING;

-- Order payment, modifier snapshot, and platform payload data.
INSERT INTO order_item_modifiers (id, order_item_id, modifier_id, modifier_name_snapshot_en, modifier_name_snapshot_ar, price_delta_snapshot, created_at, updated_at, version)
SELECT md5('dev-order-item-modifier')::uuid, id, md5('dev-modifier-garlic')::uuid, 'Garlic sauce', 'صلصة الثوم', 2.00, now(), now(), 0
FROM order_items ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO payments (id, ikal_company_id, order_id, method, status, amount, currency, provider, provider_payment_id, provider_reference, created_at, updated_at, version)
SELECT md5('dev-payment-' || row_number() over ())::uuid, '00000000-0000-0000-0000-000000000001', id,
       CASE WHEN row_number() over () = 1 THEN 'MADA' ELSE 'CASH' END,
       CASE WHEN row_number() over () = 1 THEN 'CAPTURED' ELSE 'INITIATED' END,
       grand_total, currency,
       CASE WHEN row_number() over () = 1 THEN 'DEV_GATEWAY' ELSE NULL END,
       CASE WHEN row_number() over () = 1 THEN 'DEV-PAY-001' ELSE NULL END,
       CASE WHEN row_number() over () = 1 THEN 'SAFE-REFERENCE' ELSE NULL END,
       now(), now(), 0
FROM orders ORDER BY id LIMIT 4
ON CONFLICT (id) DO NOTHING;

-- Integration catalogue and event queues.
INSERT INTO integration_providers (id, code, name_en, name_ar, type, status, created_at, updated_at, version) VALUES
 (md5('dev-provider-orders')::uuid, 'DEV_ORDER_PLATFORM', 'Development order platform', 'منصة طلبات التطوير', 'ORDER_PLATFORM', 'ACTIVE', now(), now(), 0),
 (md5('dev-provider-messaging')::uuid, 'DEV_MESSAGING', 'Development messaging', 'رسائل التطوير', 'MESSAGING', 'INACTIVE', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO integration_accounts (id, provider_id, ikal_company_id, brand_id, external_account_id, display_name, credential_secret_ref, status, created_at, updated_at, version)
SELECT md5('dev-integration-account')::uuid, md5('dev-provider-orders')::uuid,
       '00000000-0000-0000-0000-000000000001'::uuid, id,
       'DEV-ACCOUNT-001', 'Synthetic order account', 'secret://dev/order-platform/account', 'ACTIVE', now(), now(), 0
FROM brands ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO inbox_events (id, provider, external_event_id, payload_hash, status, received_at, created_at, updated_at, version) VALUES
 (md5('dev-inbox-processed')::uuid, 'DEV_ORDER_PLATFORM', 'DEV-EVENT-001', repeat('a',64), 'PROCESSED', now()-interval '1 hour', now(), now(), 0),
 (md5('dev-inbox-failed')::uuid, 'DEV_ORDER_PLATFORM', 'DEV-EVENT-002', repeat('b',64), 'FAILED', now()-interval '30 minutes', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO outbox_events (id, aggregate_type, aggregate_id, event_type, payload_json, status, attempt_count, next_attempt_at, created_at, updated_at, version)
SELECT md5('dev-outbox-pending')::uuid, 'ORDER', id, 'ORDER_UPDATED', '{"synthetic":true}'::jsonb, 'PENDING', 0, now()+interval '5 minutes', now(), now(), 0
FROM orders ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_order_payloads (
  id, ikal_company_id, sales_channel_id, integration_account_id,
  provider_code, external_event_id, external_order_id,
  raw_payload_json, payload_hash, status, order_id, created_at, updated_at, version
)
SELECT md5('dev-platform-payload')::uuid,
       '00000000-0000-0000-0000-000000000001'::uuid,
       s.id, md5('dev-integration-account')::uuid,
       'DEV_ORDER_PLATFORM', 'DEV-EVENT-ORDER-001', 'DEV-ORDER-001',
       '{"synthetic":true,"source":"dev"}'::jsonb, repeat('c',64), 'PROCESSED', o.id, now(), now(), 0
FROM (SELECT id FROM sales_channels ORDER BY id LIMIT 1) s
CROSS JOIN LATERAL (SELECT id FROM orders ORDER BY id LIMIT 1) o
ON CONFLICT (id) DO NOTHING;

-- CMS and public-content administration.
INSERT INTO pages (id, slug, title_en, title_ar, page_type, status, published_at, normalized_search_text, created_at, updated_at, version) VALUES
 (md5('dev-page-home')::uuid, 'home', 'Ikal Foods', 'إكال للأغذية', 'HOME', 'PUBLISHED', now()-interval '1 day', 'ikal foods إكال للأغذية أبها abha food hospitality', now(), now(), 0),
 (md5('dev-page-about')::uuid, 'about', 'About Ikal Foods — development', 'عن إكال للأغذية — تجريبي', 'ABOUT', 'PUBLISHED', now()-interval '1 day', 'about ikal foods development عن إكال للأغذية تجريبي', now(), now(), 0),
 (md5('dev-page-services')::uuid, 'services', 'Services — development', 'الخدمات — تجريبي', 'SERVICES', 'PUBLISHED', now()-interval '1 day', 'services development الخدمات تجريبي', now(), now(), 0),
 (md5('dev-page-contact')::uuid, 'contact', 'Contact — development', 'تواصل معنا — تجريبي', 'CONTACT', 'PUBLISHED', now()-interval '1 day', 'contact development تواصل معنا تجريبي', now(), now(), 0),
 (md5('dev-page-faq')::uuid, 'faq', 'Frequently asked questions — development', 'الأسئلة الشائعة — تجريبي', 'FAQ', 'PUBLISHED', now()-interval '1 day', 'faq development الأسئلة الشائعة تجريبي', now(), now(), 0)
ON CONFLICT (id) DO UPDATE SET
 slug = EXCLUDED.slug, title_en = EXCLUDED.title_en, title_ar = EXCLUDED.title_ar,
 page_type = EXCLUDED.page_type, status = EXCLUDED.status,
 published_at = EXCLUDED.published_at,
 normalized_search_text = EXCLUDED.normalized_search_text,
 deleted_at = NULL, deleted_by = NULL, updated_at = now();

-- Remove superseded deterministic Home blocks from the earlier Dev fixture shape.
DELETE FROM content_blocks
WHERE id IN (md5('dev-block-hero')::uuid, md5('dev-block-body')::uuid);

INSERT INTO content_blocks (id, page_id, block_key, content_en, content_ar, type, sort_order, status, created_at, updated_at, version) VALUES
 (md5('dev-block-home-hero')::uuid, md5('dev-page-home')::uuid, 'hero', E'Ikal Foods\nFood experiences rooted in Abha, designed for modern Saudi life.', E'إكال للأغذية\nتجارب غذائية تنطلق من أبها وتواكب أسلوب الحياة السعودي الحديث.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-home-media')::uuid, md5('dev-page-home')::uuid, 'hero-media', '/catalog/v1/ikal/company/home-hero-v1.webp', '/catalog/v1/ikal/company/home-hero-v1.webp', 'IMAGE', 1, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-home-cta')::uuid, md5('dev-page-home')::uuid, 'hero-cta', 'Explore our services|/services|Our story|/about', 'اكتشف خدماتنا|/services|قصتنا|/about', 'CALL_TO_ACTION', 2, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-home-service-outlets')::uuid, md5('dev-page-home')::uuid, 'service-outlets', E'Outlets & hospitality\nWelcoming physical food experiences shaped for Saudi customers.\nAvailability varies by brand and location.', E'المنافذ والضيافة\nتجارب غذائية ترحيبية في منافذ فعلية صُممت لعملائنا في المملكة.\nيختلف التوفر حسب العلامة والموقع.', 'FEATURE_LIST', 10, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-home-service-kitchens')::uuid, md5('dev-page-home')::uuid, 'service-kitchens', E'Kitchens & operations\nConnected kitchens and operations coordinated through one centralized platform.\nService coverage follows each operating location.', E'المطابخ والتشغيل\nمطابخ وعمليات مترابطة تُدار عبر منصة مركزية واحدة.\nيعتمد نطاق الخدمة على كل موقع تشغيلي.', 'FEATURE_LIST', 11, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-home-service-digital')::uuid, md5('dev-page-home')::uuid, 'service-digital-channels', E'Digital channels\nConvenient digital touchpoints that connect customers with the right food experience.\nChannel availability varies by brand.', E'القنوات الرقمية\nقنوات رقمية مريحة تصل العملاء بالتجربة الغذائية المناسبة.\nيختلف توفر القنوات حسب العلامة.', 'FEATURE_LIST', 12, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-home-story-title')::uuid, md5('dev-page-home')::uuid, 'abha-story-title', 'Our story', 'قصتنا', 'RICH_TEXT', 20, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-home-body')::uuid, md5('dev-page-home')::uuid, 'abha-story', '<p>Ikal is a multi-brand food company based in Abha, Saudi Arabia. Through one centralized platform, we bring together physical outlets, kitchens and digital channels to create a premium, clean, convenient and modern experience.</p>', '<p>إكال شركة أغذية متعددة العلامات مقرها أبها في المملكة العربية السعودية. ومن خلال منصة مركزية واحدة، نجمع بين المنافذ الفعلية والمطابخ والقنوات الرقمية لنقدم تجربة راقية ونظيفة ومريحة وعصرية.</p>', 'RICH_TEXT', 21, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-hero')::uuid, md5('dev-page-about')::uuid, 'hero', 'Synthetic About hero for local development.', 'واجهة تعريفية اصطناعية للتطوير المحلي.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-body')::uuid, md5('dev-page-about')::uuid, 'body', 'Synthetic origin, mission, values, and culture content. No production claim is implied.', 'محتوى اصطناعي عن النشأة والرسالة والقيم والثقافة، ولا يمثل ادعاءً إنتاجياً.', 'RICH_TEXT', 1, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-hero')::uuid, md5('dev-page-services')::uuid, 'hero', 'Synthetic Services hero for local development.', 'واجهة خدمات اصطناعية للتطوير المحلي.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-list')::uuid, md5('dev-page-services')::uuid, 'services', 'Development-only service-channel guidance; availability remains backend-authoritative.', 'إرشادات تجريبية لقنوات الخدمة؛ ويظل التوفر من صلاحية الخادم.', 'FEATURE_LIST', 1, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-contact-hero')::uuid, md5('dev-page-contact')::uuid, 'hero', 'Synthetic Contact introduction for local development.', 'مقدمة تواصل اصطناعية للتطوير المحلي.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-contact-details')::uuid, md5('dev-page-contact')::uuid, 'contact-details', 'Development contact channel: contact@example.invalid.', 'قناة تواصل تجريبية: contact@example.invalid.', 'CONTACT_DETAILS', 1, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-faq-hero')::uuid, md5('dev-page-faq')::uuid, 'hero', 'Synthetic FAQ introduction for local development.', 'مقدمة أسئلة شائعة اصطناعية للتطوير المحلي.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 -- Pipe Q&A pairs: Public SPA faq-projection parses Question|Answer pairs (never invents answers).
 (md5('dev-block-faq-body')::uuid, md5('dev-page-faq')::uuid, 'body',
  'How do I apply for a job?|Open Careers, choose a published role, and submit the application form with a clean CV scan.|How do I contact Ikal Foods?|Use the Contact page form. Messages are received by the local management queue for development.|Is this production content?|No. These FAQ answers are synthetic fixtures for local Public SPA acceptance only.',
  'كيف أتقدّم لوظيفة؟|افتح الوظائف، اختر دوراً منشوراً، وأرسل نموذج الطلب مع فحص سيرة ذاتية نظيف.|كيف أتواصل مع إكال للأغذية؟|استخدم نموذج صفحة التواصل. تُستلم الرسائل في طابور الإدارة المحلي للتطوير.|هل هذا محتوى إنتاجي؟|لا. إجابات الأسئلة الشائعة هذه تجهيزات اصطناعية لقبول الواجهة العامة محلياً فقط.',
  'RICH_TEXT', 1, 'ACTIVE', now(), now(), 0)
ON CONFLICT (id) DO UPDATE SET
 page_id = EXCLUDED.page_id, block_key = EXCLUDED.block_key,
 content_en = EXCLUDED.content_en, content_ar = EXCLUDED.content_ar,
 type = EXCLUDED.type, sort_order = EXCLUDED.sort_order, status = EXCLUDED.status,
 deleted_at = NULL, deleted_by = NULL, updated_at = now();

INSERT INTO banners (id, brand_id, title_en, title_ar, image_file_id, target_url, status, created_at, updated_at, version)
SELECT md5('dev-banner')::uuid, id, 'Development promotion', 'عرض تجريبي', 'dev-banner-image', '/menus', 'ACTIVE', now(), now(), 0
FROM brands ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO faqs (id, question_en, question_ar, answer_en, answer_ar, sort_order, status, created_at, updated_at, version) VALUES
 (md5('dev-faq-1')::uuid, 'How do I test an order?', 'كيف أختبر طلباً؟', 'Use a synthetic Dev customer and outlet.', 'استخدم عميلاً وفرعاً اصطناعيين في التطوير.', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-faq-2')::uuid, 'Is this production data?', 'هل هذه بيانات إنتاج؟', 'No. Every record is synthetic and Dev-only.', 'لا. كل السجلات اصطناعية وللتطوير فقط.', 1, 'ACTIVE', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO legal_documents (id, type, document_version, title_en, title_ar, body_en, body_ar, status, published_at, created_at, updated_at, version) VALUES
 (md5('dev-legal-privacy-3.1')::uuid, 'PRIVACY_POLICY', '3.1',
  'Privacy policy', 'سياسة الخصوصية',
  $legal$<h2>1. General information</h2><p>This privacy policy explains how Ikal collects, uses and protects personal information when you use the Luqma application. It follows Saudi PDPL practices required by the Ikal knowledge base. This published version is the local-development notice and is not a production legal compliance claim.</p><h2>2. Information we collect</h2><p>Account name, mobile number, email, order details, addresses, payment processing through approved providers without raw card data, and operational usage data without tokens or passwords in logs.</p>$legal$,
  $legal$<h2>1. معلومات عامة</h2><p>توضح سياسة الخصوصية هذه كيفية جمع إكال لمعلوماتك الشخصية واستخدامها وحمايتها عند استخدام تطبيق لقمة وفق ممارسات نظام حماية البيانات الشخصية السعودي. هذه النسخة المنشورة إشعار للتطوير المحلي وليست ادعاء امتثال للإنتاج.</p><h2>2. المعلومات التي نجمعها</h2><p>اسم الحساب ورقم الجوال والبريد وتفاصيل الطلبات والعناوين ومعالجة الدفع عبر مزودين معتمدين دون بيانات بطاقة خام وبيانات تشغيل دون رموز أو كلمات مرور في السجلات.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0),
 (md5('dev-legal-terms-published-3.1')::uuid, 'TERMS_AND_CONDITIONS', '3.1',
  'Terms and conditions', 'الشروط والأحكام',
  $legal$<h2>1. Scope</h2><p>These terms govern the Luqma ordering application. Prices, quotes, orders and payment state are committed only by the backend. A provider redirect is never a paid state.</p>$legal$,
  $legal$<h2>1. النطاق</h2><p>تحكم هذه الشروط تطبيق طلبات لقمة. لا تُعتمد الأسعار وعروض الأسعار والطلبات وحالة الدفع إلا من الخادم. إعادة توجيه المزود ليست حالة دفع مكتمل.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0),
 (md5('dev-legal-cookie-3.1')::uuid, 'COOKIE_POLICY', '3.1',
  'Cookie policy', 'سياسة ملفات الارتباط',
  $legal$<h2>1. Cookies</h2><p>Optional analytics and marketing cookies stay off by default and must not load before a versioned consent grant. Necessary storage never keeps access tokens in browser storage.</p>$legal$,
  $legal$<h2>1. ملفات الارتباط</h2><p>تبقى ملفات التحليل والتسويق الاختيارية متوقفة افتراضياً ولا تُحمّل قبل موافقة مرتبطة بالإصدار. لا يحفظ التخزين الضروري رموز الوصول في المتصفح.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0),
 (md5('dev-legal-refund-3.1')::uuid, 'REFUND_POLICY', '3.1',
  'Cancellation and refund policy', 'سياسة الإلغاء والاسترداد',
  $legal$<h2>1. Eligibility</h2><p>Cancellation and refund depend on order state, payment state, fulfillment progress, configured policy and permission. The backend evaluates eligibility and applies refunds through idempotent events.</p>$legal$,
  $legal$<h2>1. الأهلية</h2><p>يعتمد الإلغاء والاسترداد على حالة الطلب والدفع وتقدم التجهيز والسياسة والصلاحية. يقيّم الخادم الأهلية ويطبق الاسترداد عبر أحداث غير قابلة للتكرار.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0),
 (md5('dev-legal-delivery-3.1')::uuid, 'DELIVERY_POLICY', '3.1',
  'Delivery policy', 'سياسة التوصيل',
  $legal$<h2>1. Serviceability</h2><p>Delivery requires an open eligible outlet, an active zone, a valid address coordinate and an available delivery mode. The server computes fees. Clients must not invent courier coordinates.</p>$legal$,
  $legal$<h2>1. إمكانية الخدمة</h2><p>يتطلب التوصيل فرعاً مؤهلاً مفتوحاً ومنطقة نشطة وإحداثي عنوان صالح ووضع توصيل متاح. يحسب الخادم الرسوم. لا يجوز للعميل اختراع إحداثيات المندوب.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0),
 (md5('dev-legal-applicant-notice-3.1')::uuid, 'APPLICANT_PRIVACY_NOTICE', '3.1',
  'Applicant privacy notice', 'إشعار خصوصية المتقدم',
  $legal$<h2>1. Applicants</h2><p>Applications collect only contracted fields. A CV must reach CLEAN/ACTIVE scan state before it may be referenced. Sensitive detail and CV download require a separate permission and audit.</p>$legal$,
  $legal$<h2>1. المتقدمون</h2><p>تجمع الطلبات الحقول المتعاقد عليها فقط. يجب أن يصل ملف السيرة إلى حالة فحص نظيفة/نشطة قبل الإشارة إليه. يتطلب التفصيل الحساس وتنزيل السيرة صلاحية منفصلة وتدقيقاً.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0),
 (md5('dev-legal-contact-notice-3.1')::uuid, 'CUSTOMER_PRIVACY_NOTICE', '3.1',
  'Customer privacy notice', 'إشعار خصوصية العميل',
  $legal$<h2>1. Customers</h2><p>Customer and contact details are used to process the enquiry or order, authenticate the SELF-scoped session and honour later privacy requests. They are not a marketing list without a separate versioned consent.</p>$legal$,
  $legal$<h2>1. العملاء</h2><p>تُستخدم بيانات العميل والتواصل لمعالجة الاستفسار أو الطلب وتوثيق جلسة نطاق الذات وتنفيذ طلبات الخصوصية. ليست قائمة تسويق دون موافقة منفصلة مرتبطة بالإصدار.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0),
 (md5('dev-legal-employee-notice-3.1')::uuid, 'EMPLOYEE_PRIVACY_NOTICE', '3.1',
  'Employee privacy notice', 'إشعار خصوصية الموظف',
  $legal$<h2>1. Employees</h2><p>Employee identity, assignments, documents, attendance, requests and payroll summaries are separated by permission. Sensitive fields are excluded from lists. Downloads are audited.</p>$legal$,
  $legal$<h2>1. الموظفون</h2><p>تُفصل هوية الموظف والتعيينات والمستندات والحضور والطلبات وملخصات الرواتب حسب الصلاحية. تُستبعد الحقول الحساسة من القوائم. يُدقَّق التنزيل.</p>$legal$,
  'PUBLISHED', now()-interval '1 day', now(), now(), 0)
ON CONFLICT (type, document_version) DO UPDATE SET
 title_en = EXCLUDED.title_en, title_ar = EXCLUDED.title_ar,
 body_en = EXCLUDED.body_en, body_ar = EXCLUDED.body_ar,
 status = EXCLUDED.status, published_at = EXCLUDED.published_at,
 deleted_at = NULL, deleted_by = NULL, updated_at = now();

-- Preserve the former Terms draft as a management-only lifecycle fixture.
UPDATE legal_documents
SET status = 'DRAFT', published_at = NULL, updated_at = now()
WHERE id = md5('dev-legal-terms')::uuid;

INSERT INTO contact_messages (
  id, ikal_company_id, sender_name, sender_email, sender_phone, subject,
  message_body, source_page, source_app, status, submitted_at,
  resolved_by, resolved_at, resolution_note, created_at, updated_at, version
) VALUES
 (md5('dev-contact-new')::uuid, '00000000-0000-0000-0000-000000000001', 'Synthetic Visitor', 'visitor@example.invalid', '+966500000901', 'Development enquiry', 'Synthetic contact message used only for Dev workflow testing.', '/contact', 'IkalFoodSPA', 'NEW', now()-interval '2 hours', NULL, NULL, NULL, now(), now(), 0),
 (md5('dev-contact-resolved')::uuid, '00000000-0000-0000-0000-000000000001', 'Synthetic Visitor Two', 'visitor2@example.invalid', '+966500000902', 'Resolved enquiry', 'Synthetic resolved contact message.', '/contact', 'IkalFoodSPA', 'RESOLVED', now()-interval '2 days', '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid, now()-interval '1 day', 'Resolved during synthetic development workflow.', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

-- Customer privacy, engagement, and complaint detail records.
INSERT INTO customer_addresses (id, customer_id, label, city, district, address_line, latitude, longitude, default_address, created_at, updated_at, version)
SELECT md5('dev-customer-address-'||id)::uuid, id, 'Synthetic home', 'Riyadh', 'Development District', 'Synthetic address - not deliverable', 24.7136, 46.6753, true, now(), now(), 0
FROM customers customer
WHERE NOT EXISTS (
  SELECT 1 FROM customer_addresses address
  WHERE address.customer_id = customer.id
    AND address.default_address
    AND address.deleted_at IS NULL
)
ORDER BY id LIMIT 4 ON CONFLICT (id) DO NOTHING;

INSERT INTO customer_consents (id, customer_id, type, granted, granted_at, withdrawn_at, source, created_at, updated_at, version)
SELECT md5('dev-consent-'||id)::uuid, id, 'CUSTOMER_PRIVACY_NOTICE', true, now()-interval '30 days', NULL, 'DEV_FIXTURE', now(), now(), 0
FROM customers customer
WHERE NOT EXISTS (
  SELECT 1 FROM customer_consents existing
  WHERE existing.customer_id = customer.id
    AND existing.type = 'CUSTOMER_PRIVACY_NOTICE'
)
ORDER BY id LIMIT 4 ON CONFLICT (id) DO NOTHING;

INSERT INTO customer_consent_history (id, customer_id, consent_id, type, action, source, occurred_at, actor_user_id)
SELECT md5('dev-consent-history-'||customer.id)::uuid, customer.id, consent.id,
       'CUSTOMER_PRIVACY_NOTICE', 'GRANTED', 'DEV_FIXTURE', now()-interval '30 days',
       '0828642c-b100-409f-8c91-ca36d21e0c9f'
FROM customers customer
JOIN customer_consents consent
  ON consent.customer_id = customer.id
 AND consent.type = 'CUSTOMER_PRIVACY_NOTICE'
ORDER BY customer.id LIMIT 4 ON CONFLICT (id) DO NOTHING;

INSERT INTO customer_ratings (id, customer_id, order_id, menu_item_id, rating, comment, status, created_at, updated_at, version)
SELECT md5('dev-rating')::uuid, o.customer_id, o.id, oi.menu_item_id, 5, 'Synthetic positive rating.', 'APPROVED', now(), now(), 0
FROM orders o JOIN order_items oi ON oi.order_id=o.id WHERE o.customer_id IS NOT NULL ORDER BY o.id LIMIT 1
ON CONFLICT (id) DO NOTHING;

INSERT INTO customer_comments (id, customer_id, menu_item_id, body, status, created_at, updated_at, version)
SELECT md5('dev-comment')::uuid, c.id, m.id, 'Synthetic moderation comment.', 'PENDING_MODERATION', now(), now(), 0
FROM (SELECT id FROM customers ORDER BY id LIMIT 1) c CROSS JOIN LATERAL (SELECT id FROM menu_items ORDER BY id LIMIT 1) m
ON CONFLICT (id) DO NOTHING;

INSERT INTO complaint_replies (id, complaint_id, author_user_id, body, customer_visible, created_at)
SELECT md5('dev-complaint-reply-'||id)::uuid, id, '0828642c-b100-409f-8c91-ca36d21e0c9f', 'Synthetic reply for complaint workflow testing.', true, now()
FROM complaints ORDER BY id LIMIT 4 ON CONFLICT (id) DO NOTHING;

-- Files and HR/legal documents. Storage keys are opaque and no object is created.
INSERT INTO file_assets (id, ikal_company_id, legal_entity_id, brand_id, original_filename, safe_display_filename, storage_key, content_type, size_bytes, purpose, scan_status, status, uploaded_by, uploaded_at, created_at, updated_at, version)
SELECT md5('dev-file-employee')::uuid, '00000000-0000-0000-0000-000000000001', l.id, b.id,
       'synthetic-contract.pdf', 'synthetic-contract.pdf', 'files/11111111-1111-4111-8111-111111111111', 'application/pdf', 2048, 'EMPLOYEE_DOCUMENT', 'CLEAN', 'ACTIVE',
       '0828642c-b100-409f-8c91-ca36d21e0c9f', now(), now(), now(), 0
FROM (SELECT id FROM legal_entities ORDER BY id LIMIT 1) l CROSS JOIN LATERAL (SELECT id FROM brands ORDER BY id LIMIT 1) b
ON CONFLICT (id) DO NOTHING;

INSERT INTO file_upload_tickets (id, ikal_company_id, original_filename, safe_display_filename, storage_key, content_type, size_bytes, purpose, uploaded_by, expires_at, status, created_at, updated_at, version)
VALUES (md5('dev-upload-ticket')::uuid, '00000000-0000-0000-0000-000000000001', 'pending-image.png', 'pending-image.png', 'files/22222222-2222-4222-8222-222222222222', 'image/png', 1024, 'MENU_IMAGE', '0828642c-b100-409f-8c91-ca36d21e0c9f', now()+interval '30 minutes', 'PENDING', now(), now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO employee_documents (id, ikal_company_id, employee_id, type, file_id, status, expires_at, created_at, updated_at, version)
SELECT md5('dev-employee-document')::uuid, '00000000-0000-0000-0000-000000000001', id, 'EMPLOYMENT_CONTRACT', md5('dev-file-employee')::uuid, 'ACTIVE', current_date+365, now(), now(), 0
FROM employees ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

INSERT INTO legal_entity_certificates (id, legal_entity_id, type, file_secret_ref, issued_at, expires_at, status, created_at, updated_at, version)
SELECT md5('dev-legal-certificate')::uuid, id, 'COMMERCIAL_REGISTRATION', 'secret://dev/legal-entity/certificate', current_date-30, current_date+335, 'ACTIVE', now(), now(), 0
FROM legal_entities ORDER BY id LIMIT 1 ON CONFLICT (id) DO NOTHING;

-- Organization structure.
INSERT INTO departments (id, ikal_company_id, legal_entity_id, brand_id, code, name_en, name_ar, status, created_at, updated_at, version)
SELECT md5('dev-department')::uuid, b.ikal_company_id, b.legal_entity_id, b.id,
       'DEV-OPS', 'Development Operations', 'عمليات التطوير', 'ACTIVE', now(), now(), 0
FROM brands b
WHERE b.legal_entity_id IS NOT NULL AND b.deleted_at IS NULL
ORDER BY b.id LIMIT 1
ON CONFLICT (id) DO NOTHING;

INSERT INTO cost_centers (id, ikal_company_id, legal_entity_id, brand_id, code, name_en, name_ar, status, created_at, updated_at, version)
SELECT md5('dev-cost-center')::uuid, b.ikal_company_id, l.id, b.id, 'DEV-OPS-001', 'Development Operations', 'عمليات التطوير', 'ACTIVE', now(), now(), 0
FROM brands b JOIN legal_entities l ON l.id = b.legal_entity_id
WHERE b.deleted_at IS NULL
ORDER BY b.id LIMIT 1
ON CONFLICT (id) DO NOTHING;

-- Safe notifications and expired/revoked authentication lifecycle evidence.
INSERT INTO notifications (id, recipient_user_id, type, title_en, title_ar, message_en, message_ar, status, read_at, created_at, updated_at, version) VALUES
 (md5('dev-notification-unread')::uuid, '0828642c-b100-409f-8c91-ca36d21e0c9f', 'SYSTEM', 'Synthetic system notice', 'إشعار نظام اصطناعي', 'Development-only notification.', 'إشعار للتطوير فقط.', 'UNREAD', NULL, now(), now(), 0),
 (md5('dev-notification-read')::uuid, '0828642c-b100-409f-8c91-ca36d21e0c9f', 'SECURITY', 'Synthetic security notice', 'إشعار أمان اصطناعي', 'Development-only security notification.', 'إشعار أمان للتطوير فقط.', 'READ', now(), now()-interval '1 hour', now(), 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO mfa_enrollments (id, user_id, method, credential_secret_ref, status, enrolled_at, verified_at, revoked_at)
SELECT md5('dev-revoked-mfa')::uuid, id, 'TOTP', 'secret://dev/revoked-mfa', 'REVOKED', now()-interval '60 days', now()-interval '59 days', now()-interval '30 days'
FROM app_users WHERE id <> '0828642c-b100-409f-8c91-ca36d21e0c9f' ORDER BY id LIMIT 1
ON CONFLICT (id) DO NOTHING;

INSERT INTO otp_verifications (id, phone, purpose, otp_hash, expires_at, attempts, status, ip_address, max_attempts) VALUES
 (md5('dev-expired-otp')::uuid, '+966500009991', 'LOGIN', '$2a$12$syntheticExpiredHashNotUsable000000000000000000000', now()-interval '1 day', 1, 'EXPIRED', '127.0.0.1', 5),
 (md5('dev-locked-otp')::uuid, '+966500009992', 'PASSWORD_RESET', '$2a$12$syntheticLockedHashNotUsable0000000000000000000000', now()-interval '1 hour', 5, 'LOCKED', '127.0.0.1', 5)
ON CONFLICT (id) DO NOTHING;

INSERT INTO password_reset_tokens (id, user_id, token_hash, issued_at, expires_at, used_at, revoked_at, status, request_ip_address) VALUES
 (md5('dev-used-reset')::uuid, '0828642c-b100-409f-8c91-ca36d21e0c9f', repeat('d',64), now()-interval '3 days', now()-interval '2 days', now()-interval '2 days 12 hours', NULL, 'USED', '127.0.0.1'),
 (md5('dev-expired-reset')::uuid, '0828642c-b100-409f-8c91-ca36d21e0c9f', repeat('e',64), now()-interval '3 days', now()-interval '2 days', NULL, NULL, 'EXPIRED', '127.0.0.1')
ON CONFLICT (id) DO NOTHING;

INSERT INTO refresh_tokens (id, user_id, token_hash, token_family_id, issued_at, expires_at, last_used_at, revoked_at, revocation_reason) VALUES
 (md5('dev-revoked-refresh')::uuid, '0828642c-b100-409f-8c91-ca36d21e0c9f', repeat('f',64), md5('dev-refresh-family')::uuid, now()-interval '10 days', now()-interval '3 days', now()-interval '9 days', now()-interval '8 days', 'DEV_SYNTHETIC_REVOKED')
ON CONFLICT (id) DO NOTHING;

COMMIT;
