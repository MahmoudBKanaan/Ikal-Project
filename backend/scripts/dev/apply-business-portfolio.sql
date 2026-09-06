-- Local-development portfolio alignment for the approved business brief.
-- This file treats IKAL_Business_Knowledge_Base_v1.0.docx as business data only.
-- It preserves the deterministic Luqma IDs so menus, hero images, prices, and app
-- integrations remain attached while replacing the visible organization catalogue.

\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
  IF current_database() NOT IN ('ikal_ops_dev', 'ikal_ops', 'ikal_ops_demo') THEN
    RAISE EXCEPTION 'Refusing to align business portfolio in unexpected database: %',
      current_database();
  END IF;
END $$;

-- Keep the deterministic CheesyPal row so existing local references remain valid.
UPDATE brands
SET brand_code = 'CHEESYPAL',
    name_en = 'CheesyPal',
    name_ar = 'تشيزي بال',
    brand_type = 'CASUAL_FAST_FOOD',
    positioning = 'VALUE',
    description_en = 'Pre-opening American restaurant focused on burgers and pizza. Exact venue and launch details remain to be confirmed.',
    description_ar = 'مطعم أمريكي قيد التجهيز يركز على البرغر والبيتزا. لا تزال تفاصيل الموقع وموعد الافتتاح بحاجة إلى تأكيد.',
    normalized_search_text = ikal_normalize_arabic_search('تشيزي بال CheesyPal'),
    status = 'ACTIVE',
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
WHERE id = '00000000-0000-0000-0000-000000000103';

UPDATE brands
SET name_en = CASE brand_code
      WHEN 'LUQMA' THEN 'Luqma'
      WHEN 'SHHALA' THEN 'SH''Hala'
      WHEN 'SHABAB' THEN 'Shabab'
      ELSE name_en
    END,
    name_ar = CASE brand_code
      WHEN 'LUQMA' THEN 'لقمة'
      WHEN 'SHHALA' THEN 'شهالة'
      WHEN 'SHABAB' THEN 'شباب'
      ELSE name_ar
    END,
    brand_type = CASE brand_code
      WHEN 'LUQMA' THEN 'ONLINE_ORDERING_RESTAURANT'
      WHEN 'SHHALA' THEN 'DRIVE_THROUGH_CAFE'
      WHEN 'SHABAB' THEN 'TRADITIONAL_KITCHEN'
      ELSE brand_type
    END,
    positioning = CASE brand_code
      WHEN 'LUQMA' THEN 'PREMIUM'
      WHEN 'SHHALA' THEN 'CORE'
      WHEN 'SHABAB' THEN 'CORE'
      ELSE positioning
    END,
    description_en = CASE brand_code
      WHEN 'LUQMA' THEN 'Premium pickup and local-delivery restaurant in the Al Mahalah area, serving Italian, Turkish, and American cuisine through digital ordering.'
      WHEN 'SHHALA' THEN 'Operational drive-through tea, coffee, and snack brand rooted in Saudi hospitality and fast roadside service.'
      WHEN 'SHABAB' THEN 'Pre-opening traditional Saudi kitchen focused on authentic dishes, quality ingredients, hospitality, and family dining.'
      ELSE description_en
    END,
    description_ar = CASE brand_code
      WHEN 'LUQMA' THEN 'مطعم راقٍ للطلب والاستلام والتوصيل المحلي في منطقة المحالة، يقدم أطباقاً إيطالية وتركية وأمريكية عبر الطلب الرقمي.'
      WHEN 'SHHALA' THEN 'علامة تشغيلية لخدمة السيارات تقدم الشاي والقهوة والوجبات الخفيفة بروح الضيافة السعودية والخدمة السريعة.'
      WHEN 'SHABAB' THEN 'مطبخ سعودي تقليدي قيد التجهيز يركز على الأصالة وجودة المكونات والضيافة وتجربة العائلات.'
      ELSE description_ar
    END,
    normalized_search_text = ikal_normalize_arabic_search(
      CASE brand_code
        WHEN 'LUQMA' THEN 'لقمة Luqma'
        WHEN 'SHHALA' THEN 'شهالة SH Hala'
        WHEN 'SHABAB' THEN 'شباب Shabab'
        ELSE name_ar || ' ' || name_en
      END
    ),
    status = 'ACTIVE',
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
WHERE brand_code IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL');

-- Public development edge-case brands are not part of the requested business
-- portfolio. Soft deletion is the authoritative deletion mechanism for this model.
UPDATE brands
SET status = 'INACTIVE',
    deleted_at = COALESCE(deleted_at, now()),
    deleted_by = COALESCE(deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
WHERE brand_code NOT IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL')
  AND deleted_at IS NULL;

-- One legal entity owns all current brands. The document identifies Ikal as the
-- working company name; the supplied tax/CR/address values came from a Babel
-- letterhead whose legal relationship is unresolved, so this remains flagged as
-- synthetic test data in local development.
UPDATE legal_entities
SET brand_id = NULL,
    legal_name_en = 'Ikal',
    legal_name_ar = 'إكال',
    commercial_registration_number = '5850133638',
    vat_registration_number = '311071597700003',
    national_address = 'Abha, Al Murooj District, Prince Mohammed bin Abdulaziz Street, 7186-3402',
    country_code = 'SA',
    city = 'Abha',
    status = 'ACTIVE',
    commercial_registration_scheme = 'CRN',
    street = 'Prince Mohammed bin Abdulaziz Street',
    building_number = '7186',
    additional_number = '3402',
    district = 'Al Murooj',
    province = 'Asir',
    postal_code = '62527',
    branch_identifier = '0000',
    contact_email = 'sfnsa14@yahoo.com',
    contact_phone = '+966172268000',
    tax_registration_status = 'REGISTERED',
    synthetic_test_data = TRUE,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
WHERE id = '45f92290-a928-40a2-d543-1fda29ce03d3';

UPDATE brands
SET legal_entity_id = '45f92290-a928-40a2-d543-1fda29ce03d3',
    updated_at = now()
WHERE brand_code IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL');

UPDATE legal_entities
SET brand_id = NULL,
    status = 'SUSPENDED',
    deleted_at = COALESCE(deleted_at, now()),
    deleted_by = COALESCE(deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
WHERE id <> '45f92290-a928-40a2-d543-1fda29ce03d3'
  AND deleted_at IS NULL;

-- Retain only the Luqma branch and kitchen in active management projections.
UPDATE outlets
SET legal_entity_id = '45f92290-a928-40a2-d543-1fda29ce03d3',
    name_en = 'Luqma Branch',
    name_ar = 'فرع لقمة',
    outlet_type = 'PHYSICAL_BRANCH',
    address_en = 'Al Mahalah area, between Abha and Khamis Mushait',
    address_ar = 'منطقة المحالة بين أبها وخميس مشيط',
    city = 'Abha',
    latitude = 18.255000,
    longitude = 42.575000,
    status = 'ACTIVE',
    is_default = TRUE,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
WHERE id = '5b690f13-4151-66c3-99ea-efbf8f8e2aa5';

UPDATE outlets
SET status = 'INACTIVE',
    is_default = FALSE,
    deleted_at = COALESCE(deleted_at, now()),
    deleted_by = COALESCE(deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
WHERE id <> '5b690f13-4151-66c3-99ea-efbf8f8e2aa5'
  AND deleted_at IS NULL;

UPDATE kitchens
SET name_en = 'Luqma Kitchen',
    name_ar = 'مطبخ لقمة',
    kitchen_type = 'BRAND_KITCHEN',
    capacity_level = 80,
    status = 'ACTIVE',
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
WHERE id = 'be746a02-5312-263c-427f-2a55c6952c08';

UPDATE kitchens
SET status = 'INACTIVE',
    deleted_at = COALESCE(deleted_at, now()),
    deleted_by = COALESCE(deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
WHERE id <> 'be746a02-5312-263c-427f-2a55c6952c08'
  AND deleted_at IS NULL;

UPDATE brand_kitchens
SET status = CASE
      WHEN brand_id = '00000000-0000-0000-0000-000000000104'
       AND kitchen_id = 'be746a02-5312-263c-427f-2a55c6952c08'
        THEN 'ACTIVE'
      ELSE 'INACTIVE'
    END,
    deleted_at = CASE
      WHEN brand_id = '00000000-0000-0000-0000-000000000104'
       AND kitchen_id = 'be746a02-5312-263c-427f-2a55c6952c08'
        THEN NULL
      ELSE COALESCE(deleted_at, now())
    END,
    deleted_by = CASE
      WHEN brand_id = '00000000-0000-0000-0000-000000000104'
       AND kitchen_id = 'be746a02-5312-263c-427f-2a55c6952c08'
        THEN NULL
      ELSE COALESCE(deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid)
    END,
    updated_at = now();

-- Preserve document-backed public handles and safe synthetic contacts required by
-- the strict contact schema. Unknown URLs are not represented as verified facts.
UPDATE brand_contact_profiles contact
SET phone = CASE brand.brand_code
      WHEN 'LUQMA' THEN '+966172268400'
      WHEN 'SHHALA' THEN '+966172268101'
      WHEN 'SHABAB' THEN '+966172268102'
      ELSE '+966172268103'
    END,
    email = 'hello.' || lower(brand.brand_code) || '@ikal.local',
    google_maps_url = CASE brand.brand_code
      WHEN 'LUQMA' THEN 'https://www.google.com/maps/search/?api=1&query=Luqma+Al+Mahalah+Abha'
      ELSE 'https://www.google.com/maps/search/?api=1&query=' || replace(brand.name_en, ' ', '+') || '+Abha'
    END,
    instagram_url = CASE brand.brand_code
      WHEN 'SHHALA' THEN 'https://www.instagram.com/shhala_sa'
      WHEN 'SHABAB' THEN 'https://www.instagram.com/shabab.house'
      ELSE 'https://www.instagram.com/' || lower(brand.brand_code) || '.ikal'
    END,
    tiktok_url = CASE brand.brand_code
      WHEN 'SHHALA' THEN 'https://www.tiktok.com/@shhala_sa'
      WHEN 'SHABAB' THEN 'https://www.tiktok.com/@shabab.house'
      ELSE 'https://www.tiktok.com/@' || lower(brand.brand_code) || '.ikal'
    END,
    snapchat_url = CASE brand.brand_code
      WHEN 'SHHALA' THEN 'https://www.snapchat.com/add/shhala_sa'
      WHEN 'SHABAB' THEN 'https://www.snapchat.com/add/shabab.house'
      ELSE 'https://www.snapchat.com/add/' || lower(brand.brand_code) || '.ikal'
    END,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
FROM brands brand
WHERE contact.brand_id = brand.id
  AND brand.brand_code IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL');

INSERT INTO brand_destinations (
  id, brand_id, destination_type, url, label_en, label_ar, sort_order, status
)
VALUES
  (md5('business-shhala-website')::uuid,
   '00000000-0000-0000-0000-000000000101', 'WEBSITE',
   'https://shhala.com', 'SH''Hala website', 'موقع شهالة', 0, 'ACTIVE'),
  (md5('business-shabab-website')::uuid,
   '00000000-0000-0000-0000-000000000102', 'WEBSITE',
   'https://shabab.house.com', 'Shabab website', 'موقع شباب', 0, 'ACTIVE')
ON CONFLICT (id) DO UPDATE SET
  url = EXCLUDED.url,
  label_en = EXCLUDED.label_en,
  label_ar = EXCLUDED.label_ar,
  status = 'ACTIVE',
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

-- Keep exact-scope authorization synchronized with the visible catalogue.
UPDATE access_scopes scope
SET name_en = CASE
      WHEN scope.scope_type = 'LEGAL_ENTITY' THEN 'Ikal'
      WHEN scope.scope_type = 'OUTLET' THEN 'Luqma Branch'
      WHEN scope.scope_type = 'KITCHEN' THEN 'Luqma Kitchen'
      ELSE brand.name_en
    END,
    name_ar = CASE
      WHEN scope.scope_type = 'LEGAL_ENTITY' THEN 'إكال'
      WHEN scope.scope_type = 'OUTLET' THEN 'فرع لقمة'
      WHEN scope.scope_type = 'KITCHEN' THEN 'مطبخ لقمة'
      ELSE brand.name_ar
    END,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
FROM brands brand
WHERE (scope.scope_type = 'BRAND' AND scope.scope_id = brand.id
       AND brand.brand_code IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL'))
   OR (scope.scope_type = 'LEGAL_ENTITY'
       AND scope.scope_id = '45f92290-a928-40a2-d543-1fda29ce03d3')
   OR (scope.scope_type = 'OUTLET'
       AND scope.scope_id = '5b690f13-4151-66c3-99ea-efbf8f8e2aa5')
   OR (scope.scope_type = 'KITCHEN'
       AND scope.scope_id = 'be746a02-5312-263c-427f-2a55c6952c08');

WITH obsolete_scopes AS (
  SELECT id
  FROM access_scopes
  WHERE deleted_at IS NULL
    AND scope_type IN ('BRAND', 'LEGAL_ENTITY', 'OUTLET', 'KITCHEN')
    AND NOT (
      (scope_type = 'BRAND' AND scope_id IN (
        '00000000-0000-0000-0000-000000000101',
        '00000000-0000-0000-0000-000000000102',
        '00000000-0000-0000-0000-000000000103',
        '00000000-0000-0000-0000-000000000104'
      ))
      OR (scope_type = 'LEGAL_ENTITY' AND scope_id = '45f92290-a928-40a2-d543-1fda29ce03d3')
      OR (scope_type = 'OUTLET' AND scope_id = '5b690f13-4151-66c3-99ea-efbf8f8e2aa5')
      OR (scope_type = 'KITCHEN' AND scope_id = 'be746a02-5312-263c-427f-2a55c6952c08')
    )
)
UPDATE user_access_scopes assignment
SET deleted_at = COALESCE(assignment.deleted_at, now()),
    deleted_by = COALESCE(assignment.deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
FROM obsolete_scopes
WHERE assignment.access_scope_id = obsolete_scopes.id
  AND assignment.deleted_at IS NULL;

UPDATE access_scopes
SET deleted_at = COALESCE(deleted_at, now()),
    deleted_by = COALESCE(deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now()
WHERE deleted_at IS NULL
  AND scope_type IN ('BRAND', 'LEGAL_ENTITY', 'OUTLET', 'KITCHEN')
  AND NOT (
    (scope_type = 'BRAND' AND scope_id IN (
      '00000000-0000-0000-0000-000000000101',
      '00000000-0000-0000-0000-000000000102',
      '00000000-0000-0000-0000-000000000103',
      '00000000-0000-0000-0000-000000000104'
    ))
    OR (scope_type = 'LEGAL_ENTITY' AND scope_id = '45f92290-a928-40a2-d543-1fda29ce03d3')
    OR (scope_type = 'OUTLET' AND scope_id = '5b690f13-4151-66c3-99ea-efbf8f8e2aa5')
    OR (scope_type = 'KITCHEN' AND scope_id = 'be746a02-5312-263c-427f-2a55c6952c08')
  );

COMMIT;

SELECT 'active brands' AS item, count(*) AS count FROM brands WHERE deleted_at IS NULL
UNION ALL SELECT 'active legal entities', count(*) FROM legal_entities WHERE deleted_at IS NULL
UNION ALL SELECT 'active outlets', count(*) FROM outlets WHERE deleted_at IS NULL
UNION ALL SELECT 'active kitchens', count(*) FROM kitchens WHERE deleted_at IS NULL;
