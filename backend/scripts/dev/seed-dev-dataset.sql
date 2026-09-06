-- IFM development scenario fixture.
-- Safe scope: local/dev database only. Uses synthetic people and deterministic IDs.
-- Repeatable: every owned row is upserted by a deterministic UUID.

\set ON_ERROR_STOP on

BEGIN;

-- Bootstrap the synthetic Dev administrator after shared migrations create the
-- company, roles, permission catalogue, and company access scope.
INSERT INTO app_users (
  id, ikal_company_id, email, display_name, status, user_type, mfa_enabled,
  normalized_search_text
)
VALUES (
  '0828642c-b100-409f-8c91-ca36d21e0c9f',
  '00000000-0000-0000-0000-000000000001',
  'admin@ikal.test',
  'Test Administrator',
  'ACTIVE',
  'INTERNAL',
  false,
  'test administrator admin ikal'
)
ON CONFLICT (id) DO UPDATE SET
  status = 'ACTIVE',
  user_type = 'INTERNAL',
  mfa_enabled = false,
  failed_login_attempts = 0,
  login_locked_until = NULL,
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

INSERT INTO user_identities (
  id, user_id, provider, provider_subject, email, verified, linked_at
)
VALUES (
  md5('dev-admin-local-identity')::uuid,
  '0828642c-b100-409f-8c91-ca36d21e0c9f',
  'LOCAL_PASSWORD',
  'd83ba48a-73f7-4c6e-8686-b91bb095dfb8',
  'admin@ikal.test',
  true,
  now()
)
ON CONFLICT (id) DO UPDATE SET
  provider_subject = EXCLUDED.provider_subject,
  email = EXCLUDED.email,
  verified = true,
  linked_at = EXCLUDED.linked_at;

INSERT INTO password_credentials (user_id, password_hash, changed_at, force_reset)
VALUES (
  '0828642c-b100-409f-8c91-ca36d21e0c9f',
  '$2a$12$lgwPV3frpT9aBITL1G3JhOF6VB5iafvD2mwteFLOyLb8P4WPJ3/yG',
  now(),
  false
)
ON CONFLICT (user_id) DO UPDATE SET
  password_hash = EXCLUDED.password_hash,
  changed_at = EXCLUDED.changed_at,
  force_reset = false;

DO $$
BEGIN
  IF current_database() NOT IN ('ikal_ops_dev', 'ikal_ops', 'ikal_ops_demo') THEN
    RAISE EXCEPTION 'Refusing to seed unexpected database: %', current_database();
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM app_users
    WHERE lower(email) = 'admin@ikal.test' AND status = 'ACTIVE'
  ) THEN
    RAISE EXCEPTION 'The active Dev administrator admin@ikal.test is required';
  END IF;
END $$;

INSERT INTO user_roles (id, user_id, role_id)
SELECT
  md5('dev-admin-system-role')::uuid,
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
  id
FROM roles
WHERE code = 'system.admin' AND status = 'ACTIVE'
ON CONFLICT (id) DO UPDATE SET deleted_at = NULL, deleted_by = NULL, updated_at = now();

-- Development-only exhaustive access. This role is created by the disposable Dev
-- dataset script rather than a Flyway migration, so it cannot exist in production
-- unless someone deliberately runs a guarded Dev script against the wrong database.
-- The database-name assertion above makes that operation fail closed.
INSERT INTO roles (
  id, ikal_company_id, code, name_en, name_ar, status
)
VALUES (
  md5('dev-full-access-role')::uuid,
  '00000000-0000-0000-0000-000000000001',
  'dev.full.access',
  'Dev Full Access',
  'وصول كامل للتطوير',
  'ACTIVE'
)
ON CONFLICT (ikal_company_id, code) DO UPDATE SET
  name_en = EXCLUDED.name_en,
  name_ar = EXCLUDED.name_ar,
  status = 'ACTIVE',
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

INSERT INTO role_permissions (id, role_id, permission_id)
SELECT
  md5('dev-full-access-permission-' || permission.id::text)::uuid,
  role.id,
  permission.id
FROM roles role
CROSS JOIN permissions permission
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'dev.full.access'
  AND role.status = 'ACTIVE'
  AND role.deleted_at IS NULL
  AND permission.deleted_at IS NULL
ON CONFLICT (role_id, permission_id) DO UPDATE SET
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

INSERT INTO user_roles (id, user_id, role_id)
SELECT
  md5('dev-admin-full-access-role')::uuid,
  user_account.id,
  role.id
FROM app_users user_account
CROSS JOIN roles role
WHERE lower(user_account.email) = 'admin@ikal.test'
  AND user_account.status = 'ACTIVE'
  AND user_account.deleted_at IS NULL
  AND role.ikal_company_id = user_account.ikal_company_id
  AND role.code = 'dev.full.access'
  AND role.status = 'ACTIVE'
  AND role.deleted_at IS NULL
ON CONFLICT (id) DO UPDATE SET
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

-- The requested Dev administrator combines technical System Admin access with the
-- seeded CEO business catalogue. Backend authorization remains authoritative.
INSERT INTO user_roles (id, user_id, role_id)
SELECT
  md5('dev-admin-ceo-role')::uuid,
  u.id,
  r.id
FROM app_users u
CROSS JOIN roles r
WHERE lower(u.email) = 'admin@ikal.test'
  AND r.code = 'ceo'
  AND r.status = 'ACTIVE'
ON CONFLICT (id) DO UPDATE SET
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

INSERT INTO user_access_scopes (id, user_id, access_scope_id)
SELECT
  md5('dev-admin-company-scope')::uuid,
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
  id
FROM access_scopes
WHERE scope_type = 'IKAL_COMPANY'
  AND scope_id = '00000000-0000-0000-0000-000000000001'
ON CONFLICT (id) DO UPDATE SET deleted_at = NULL, deleted_by = NULL, updated_at = now();

-- Additional internal directory users for permission/role/scope experiments.
INSERT INTO app_users (
  id, ikal_company_id, email, display_name, status, user_type, mfa_enabled,
  normalized_search_text
)
SELECT
  md5('dev-internal-user-' || n)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  'internal' || n || '@dev.ikal.test',
  (ARRAY['Operations Manager','HR Manager','Content Manager',
         'Customer Service Agent','Branch Manager','Read-only Auditor'])[n],
  CASE WHEN n = 6 THEN 'DISABLED' ELSE 'ACTIVE' END,
  'INTERNAL',
  false,
  'development internal user ' || n
FROM generate_series(1, 6) g(n)
ON CONFLICT (id) DO UPDATE SET
  display_name = EXCLUDED.display_name,
  status = EXCLUDED.status,
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

-- These directory accounts deliberately start without roles or scopes. They are
-- used to exercise exact administrative assignment and must never inherit the
-- CEO role or company-wide access merely because they belong to the tenant.
UPDATE user_roles assignment
SET deleted_at = COALESCE(assignment.deleted_at, now()),
    deleted_by = COALESCE(assignment.deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now(),
    updated_by = '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
    version = assignment.version + CASE WHEN assignment.deleted_at IS NULL THEN 1 ELSE 0 END
WHERE assignment.id IN (
  SELECT md5('dev-internal-user-role-' || n)::uuid
  FROM generate_series(1, 6) g(n)
);

UPDATE user_access_scopes assignment
SET deleted_at = COALESCE(assignment.deleted_at, now()),
    deleted_by = COALESCE(assignment.deleted_by, '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid),
    updated_at = now(),
    updated_by = '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
    version = assignment.version + CASE WHEN assignment.deleted_at IS NULL THEN 1 ELSE 0 END
WHERE assignment.user_id IN (
  SELECT md5('dev-internal-user-' || n)::uuid
  FROM generate_series(1, 6) g(n)
);

-- One synthetic legal entity, outlet, and kitchen per canonical brand.
INSERT INTO legal_entities (
  id, ikal_company_id, legal_name_en, legal_name_ar,
  commercial_registration_number, vat_registration_number, national_address,
  country_code, city, status
)
SELECT
  md5('dev-legal-' || b.brand_code)::uuid,
  b.ikal_company_id,
  b.name_en || ' Development Company',
  b.name_ar || ' شركة التطوير',
  'DEV-CR-' || b.brand_code,
  'DEV-VAT-' || b.brand_code,
  'Synthetic development address, Riyadh',
  'SA', 'Riyadh', 'ACTIVE'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
  legal_name_en = EXCLUDED.legal_name_en,
  legal_name_ar = EXCLUDED.legal_name_ar,
  city = EXCLUDED.city,
  status = EXCLUDED.status,
  updated_at = now();

UPDATE brands b
SET legal_entity_id = le.id, updated_at = now()
FROM legal_entities le
WHERE le.id = md5('dev-legal-' || b.brand_code)::uuid
  AND le.commercial_registration_number = 'DEV-CR-' || b.brand_code
  AND b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA');

INSERT INTO outlets (
  id, ikal_company_id, legal_entity_id, brand_id, name_en, name_ar,
  outlet_type, address_en, address_ar, city, latitude, longitude, status, is_default
)
SELECT
  md5('dev-outlet-' || b.brand_code)::uuid,
  b.ikal_company_id,
  md5('dev-legal-' || b.brand_code)::uuid,
  b.id,
  b.name_en || ' Abha',
  'فرع ' || b.name_ar,
  'PHYSICAL_BRANCH',
  'Abha, Asir',
  'أبها، عسير',
  'Abha',
  18.2164 + row_number() OVER (ORDER BY b.brand_code) * 0.001,
  42.5053 + row_number() OVER (ORDER BY b.brand_code) * 0.001,
  'ACTIVE',
  true
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
  name_en = EXCLUDED.name_en,
  name_ar = EXCLUDED.name_ar,
  outlet_type = EXCLUDED.outlet_type,
  status = EXCLUDED.status,
  is_default = EXCLUDED.is_default,
  updated_at = now();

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
    || replace(b.name_en, '’', '') || '+'
    || coalesce(o.city, 'Abha') || '+'
    || coalesce(o.latitude::text, '18.216667') || ','
    || coalesce(o.longitude::text, '42.505278'),
  'https://www.instagram.com/' || lower(b.brand_code) || '.ikal',
  'https://www.tiktok.com/@' || lower(b.brand_code) || '.ikal',
  'https://www.snapchat.com/add/' || lower(b.brand_code) || '.ikal'
FROM brands b
LEFT JOIN outlets o
  ON o.brand_id = b.id AND o.is_default = TRUE AND o.deleted_at IS NULL
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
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

INSERT INTO kitchens (
  id, ikal_company_id, outlet_id, name_en, name_ar,
  routing_key, kitchen_type, capacity_level, status
)
SELECT
  md5('dev-kitchen-' || b.brand_code)::uuid,
  b.ikal_company_id,
  md5('dev-outlet-' || b.brand_code)::uuid,
  b.name_en || ' Main Kitchen',
  b.name_ar || ' المطبخ الرئيسي',
  'GENERAL',
  'BRAND_KITCHEN',
  80,
  'ACTIVE'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
  name_en = EXCLUDED.name_en,
  name_ar = EXCLUDED.name_ar,
  routing_key = EXCLUDED.routing_key,
  kitchen_type = EXCLUDED.kitchen_type,
  capacity_level = EXCLUDED.capacity_level,
  status = EXCLUDED.status,
  deleted_at = NULL,
  deleted_by = NULL,
  updated_at = now();

-- Menus, five categories, and four bilingual items per brand.
INSERT INTO menus (id, brand_id, name_en, name_ar, status)
SELECT md5('dev-menu-' || brand_code)::uuid, id,
       name_en || ' Development Menu', name_ar || ' قائمة التطوير', 'ACTIVE'
FROM brands
WHERE brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
  name_en = EXCLUDED.name_en, name_ar = EXCLUDED.name_ar,
  status = EXCLUDED.status, updated_at = now();

INSERT INTO menu_categories (
  id, menu_id, name_en, name_ar, sort_order, status
)
SELECT md5('dev-category-main-' || b.brand_code)::uuid,
       md5('dev-menu-' || b.brand_code)::uuid,
       'Main dishes', 'الأطباق الرئيسية', 40, 'ACTIVE'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
UNION ALL
SELECT md5('dev-category-drinks-' || b.brand_code)::uuid,
       md5('dev-menu-' || b.brand_code)::uuid,
       'Drinks', 'المشروبات', 30, 'ACTIVE'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
UNION ALL
SELECT md5('dev-category-salads-' || b.brand_code)::uuid,
       md5('dev-menu-' || b.brand_code)::uuid,
       'Salads', 'سلطات', 10, 'ACTIVE'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
UNION ALL
SELECT md5('dev-category-sandwiches-' || b.brand_code)::uuid,
       md5('dev-menu-' || b.brand_code)::uuid,
       'Sandwiches', 'ساندوتش', 20, 'ACTIVE'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
UNION ALL
SELECT md5('dev-category-desserts-' || b.brand_code)::uuid,
       md5('dev-menu-' || b.brand_code)::uuid,
       'Desserts', 'حلويات', 50, 'ACTIVE'
FROM brands b
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
  name_en = EXCLUDED.name_en, name_ar = EXCLUDED.name_ar,
  sort_order = EXCLUDED.sort_order, status = EXCLUDED.status, updated_at = now();

INSERT INTO menu_items (
  id, ikal_company_id, brand_id, menu_id, menu_category_id,
  display_name_en, display_name_ar, description_en, description_ar,
  estimated_prep_minutes, preparation_station, kitchen_routing_key,
  status, normalized_search_text
)
SELECT
  md5('dev-item-' || b.brand_code || '-' || item.n)::uuid,
  b.ikal_company_id, b.id,
  md5('dev-menu-' || b.brand_code)::uuid,
  CASE WHEN item.n = 3
    THEN md5('dev-category-drinks-' || b.brand_code)::uuid
    ELSE md5('dev-category-main-' || b.brand_code)::uuid END,
  b.name_en || ' ' || CASE item.n WHEN 1 THEN 'Signature Meal' WHEN 2 THEN 'Classic Meal' WHEN 3 THEN 'Fresh Drink' ELSE 'Creamy Pasta' END,
  b.name_ar || ' ' || CASE item.n WHEN 1 THEN 'وجبة مميزة' WHEN 2 THEN 'وجبة كلاسيكية' WHEN 3 THEN 'مشروب طازج' ELSE 'باستا كريمية' END,
  'Synthetic menu item for development demonstrations',
  'عنصر قائمة تجريبي لبيئة التطوير',
  CASE item.n WHEN 1 THEN 15 WHEN 2 THEN 12 WHEN 3 THEN 3 ELSE 8 END,
  CASE item.n WHEN 1 THEN 'GRILL' WHEN 2 THEN 'PREP' WHEN 3 THEN 'BEVERAGE' ELSE 'PREP' END,
  'GENERAL',
  'ACTIVE',
  lower(b.name_en || ' dev item ' || item.n)
FROM brands b
CROSS JOIN generate_series(1, 4) AS item(n)
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
  display_name_en = EXCLUDED.display_name_en,
  display_name_ar = EXCLUDED.display_name_ar,
  description_en = EXCLUDED.description_en,
  description_ar = EXCLUDED.description_ar,
  kitchen_routing_key = EXCLUDED.kitchen_routing_key,
  status = EXCLUDED.status,
  normalized_search_text = EXCLUDED.normalized_search_text,
  updated_at = now();

INSERT INTO menu_item_prices (
  id, menu_item_id, outlet_id, sales_channel_id, price, currency,
  tax_included, valid_from, valid_to, status
)
SELECT
  md5('dev-price-' || b.brand_code || '-' || item.n)::uuid,
  md5('dev-item-' || b.brand_code || '-' || item.n)::uuid,
  md5('dev-outlet-' || b.brand_code)::uuid,
  (SELECT id FROM sales_channels WHERE code = 'IKAL_APP'),
  CASE item.n WHEN 1 THEN 34.00 WHEN 2 THEN 26.00 WHEN 3 THEN 8.00 ELSE 32.00 END,
  'SAR', false, DATE '2026-01-01', NULL, 'ACTIVE'
FROM brands b
CROSS JOIN generate_series(1, 4) AS item(n)
WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
  price = EXCLUDED.price, tax_included = EXCLUDED.tax_included,
  status = EXCLUDED.status, updated_at = now();

-- Synthetic customer directory.
INSERT INTO customers (
  id, ikal_company_id, full_name, phone, email, status,
  normalized_search_text, created_at
)
SELECT
  md5('dev-customer-' || n)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  'Development Customer ' || lpad(n::text, 2, '0'),
  '+96650000' || lpad(n::text, 4, '0'),
  'customer' || n || '@dev.ikal.test',
  CASE WHEN n = 12 THEN 'INACTIVE' ELSE 'ACTIVE' END,
  'development customer ' || n,
  now() - make_interval(days => n * 3)
FROM generate_series(1, 12) AS g(n)
ON CONFLICT (id) DO UPDATE SET
  full_name = EXCLUDED.full_name, phone = EXCLUDED.phone,
  email = EXCLUDED.email, status = EXCLUDED.status,
  normalized_search_text = EXCLUDED.normalized_search_text,
  updated_at = now();

INSERT INTO customer_addresses (
  id, customer_id, label, city, district, address_line,
  latitude, longitude, default_address, created_at, updated_at, version
)
SELECT
  md5('dev-customer-address-' || (md5('dev-customer-' || n)::uuid)::text)::uuid,
  md5('dev-customer-' || n)::uuid,
  'Synthetic home', 'Riyadh', 'Development District',
  'Synthetic address - not deliverable', 24.713600, 46.675300,
  true, now(), now(), 0
FROM generate_series(1, 12) AS g(n)
ON CONFLICT (id) DO UPDATE SET
  label = EXCLUDED.label,
  city = EXCLUDED.city,
  district = EXCLUDED.district,
  address_line = EXCLUDED.address_line,
  latitude = EXCLUDED.latitude,
  longitude = EXCLUDED.longitude,
  default_address = EXCLUDED.default_address,
  updated_at = now();

INSERT INTO customer_blacklist_records (
  id, customer_id, case_name, reason, status, created_by, updated_by,
  scope_type, scope_id, reason_code, evidence, starts_at, reviewer_id
)
SELECT
  md5('dev-blacklist-' || n)::uuid,
  md5('dev-customer-' || n)::uuid,
  'Development blacklist case ' || n,
  'Synthetic development review case ' || n,
  CASE
    WHEN n = 1 THEN 'DRAFT'
    WHEN n = 2 THEN 'ACTIVE'
    WHEN n = 3 THEN 'EXPIRED'
    ELSE 'LIFTED'
  END,
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
  'IKAL_COMPANY',
  '00000000-0000-0000-0000-000000000001'::uuid,
  'FRAUD',
  'Synthetic development evidence ' || n,
  now() - make_interval(days => n),
  CASE WHEN n = 1 THEN NULL ELSE '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid END
FROM generate_series(1, 4) g(n)
ON CONFLICT (id) DO UPDATE SET
  case_name = EXCLUDED.case_name,
  reason = EXCLUDED.reason,
  status = EXCLUDED.status,
  reason_code = EXCLUDED.reason_code,
  evidence = EXCLUDED.evidence,
  scope_type = EXCLUDED.scope_type,
  scope_id = EXCLUDED.scope_id,
  starts_at = EXCLUDED.starts_at,
  ends_at = NULL,
  reviewer_id = EXCLUDED.reviewer_id,
  updated_by = EXCLUDED.updated_by,
  updated_at = now();

-- Twelve orders distributed across all brands and lifecycle states.
WITH brand_rows AS (
  SELECT b.*, row_number() OVER (ORDER BY b.brand_code) AS rn
  FROM brands b
  WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
), scenarios AS (
  SELECT n,
    ((n - 1) % 4) + 1 AS brand_rn,
    (ARRAY['PLACED','ACCEPTED','SENT_TO_KITCHEN','PREPARING','READY','COMPLETED'])[((n - 1) % 6) + 1] AS order_status
  FROM generate_series(1, 12) g(n)
)
INSERT INTO orders (
  id, ikal_company_id, legal_entity_id, brand_id, outlet_id, kitchen_id,
  customer_id, sales_channel_id, order_type, status,
  subtotal, discount_total, delivery_fee, tax_total, grand_total,
  currency, customer_note, placed_at, created_at,
  delivery_address_id, delivery_address_label, delivery_city,
  delivery_district, delivery_address_line, delivery_latitude,
  delivery_longitude
)
SELECT
  md5('dev-order-' || s.n)::uuid,
  b.ikal_company_id,
  md5('dev-legal-' || b.brand_code)::uuid,
  b.id,
  md5('dev-outlet-' || b.brand_code)::uuid,
  md5('dev-kitchen-' || b.brand_code)::uuid,
  md5('dev-customer-' || s.n)::uuid,
  (SELECT id FROM sales_channels WHERE code = 'IKAL_APP'),
  CASE WHEN s.n % 3 = 0 THEN 'DINE_IN' WHEN s.n % 3 = 1 THEN 'PICKUP' ELSE 'DELIVERY' END,
  s.order_status,
  34.00, 0.00, CASE WHEN s.n % 3 = 2 THEN 8.00 ELSE 0.00 END,
  5.10, 39.10 + CASE WHEN s.n % 3 = 2 THEN 8.00 ELSE 0.00 END,
  'SAR', CASE WHEN s.n % 4 = 0 THEN 'Synthetic allergy note' ELSE NULL END,
  now() - make_interval(hours => s.n * 2),
  now() - make_interval(hours => s.n * 2),
  CASE WHEN s.n % 3 = 2 THEN
    md5('dev-customer-address-' || (md5('dev-customer-' || s.n)::uuid)::text)::uuid END,
  CASE WHEN s.n % 3 = 2 THEN 'Synthetic home' END,
  CASE WHEN s.n % 3 = 2 THEN 'Riyadh' END,
  CASE WHEN s.n % 3 = 2 THEN 'Development District' END,
  CASE WHEN s.n % 3 = 2 THEN 'Synthetic address - not deliverable' END,
  CASE WHEN s.n % 3 = 2 THEN 24.713600 END,
  CASE WHEN s.n % 3 = 2 THEN 46.675300 END
FROM scenarios s
JOIN brand_rows b ON b.rn = s.brand_rn
ON CONFLICT (id) DO UPDATE SET
  ikal_company_id = EXCLUDED.ikal_company_id,
  legal_entity_id = EXCLUDED.legal_entity_id,
  brand_id = EXCLUDED.brand_id,
  outlet_id = EXCLUDED.outlet_id,
  kitchen_id = EXCLUDED.kitchen_id,
  customer_id = EXCLUDED.customer_id,
  sales_channel_id = EXCLUDED.sales_channel_id,
  order_type = EXCLUDED.order_type,
  status = EXCLUDED.status,
  customer_note = EXCLUDED.customer_note,
  delivery_address_id = EXCLUDED.delivery_address_id,
  delivery_address_label = EXCLUDED.delivery_address_label,
  delivery_city = EXCLUDED.delivery_city,
  delivery_district = EXCLUDED.delivery_district,
  delivery_address_line = EXCLUDED.delivery_address_line,
  delivery_latitude = EXCLUDED.delivery_latitude,
  delivery_longitude = EXCLUDED.delivery_longitude,
  updated_at = now();

WITH brand_rows AS (
  SELECT b.*, row_number() OVER (ORDER BY b.brand_code) AS rn
  FROM brands b
  WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
), scenarios AS (
  SELECT n, ((n - 1) % 4) + 1 AS brand_rn,
    (ARRAY['PENDING','CONFIRMED','PREPARING','PREPARING','READY','COMPLETED'])[((n - 1) % 6) + 1] AS item_status
  FROM generate_series(1, 12) g(n)
)
INSERT INTO order_items (
  id, order_id, menu_item_id, item_name_snapshot_en, item_name_snapshot_ar,
  quantity, unit_price, total_price, status, kitchen_id
)
SELECT
  md5('dev-order-item-' || s.n)::uuid,
  md5('dev-order-' || s.n)::uuid,
  md5('dev-item-' || b.brand_code || '-1')::uuid,
  b.name_en || ' Signature Meal',
  b.name_ar || ' وجبة مميزة',
  1, 34.00, 34.00, s.item_status,
  md5('dev-kitchen-' || b.brand_code)::uuid
FROM scenarios s
JOIN brand_rows b ON b.rn = s.brand_rn
ON CONFLICT (id) DO UPDATE SET
  order_id = EXCLUDED.order_id,
  menu_item_id = EXCLUDED.menu_item_id,
  item_name_snapshot_en = EXCLUDED.item_name_snapshot_en,
  item_name_snapshot_ar = EXCLUDED.item_name_snapshot_ar,
  quantity = EXCLUDED.quantity,
  unit_price = EXCLUDED.unit_price,
  total_price = EXCLUDED.total_price,
  status = EXCLUDED.status,
  kitchen_id = EXCLUDED.kitchen_id,
  updated_at = now();

-- Delivery-like operational history uses the authoritative order lifecycle.
-- There is no dedicated delivery domain table in the implemented backend.
INSERT INTO order_status_history (
  id, order_id, from_status, to_status, changed_by, reason, changed_at
)
SELECT
  md5('dev-delivery-history-' || n)::uuid,
  md5('dev-order-' || n)::uuid,
  'READY',
  'OUT_FOR_DELIVERY',
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
  'Synthetic development delivery dispatch',
  now() - make_interval(mins => n * 10)
FROM generate_series(2, 10, 4) g(n)
ON CONFLICT (id) DO NOTHING;

-- Complaints with varied states and safe synthetic text.
WITH brand_rows AS (
  SELECT b.*, row_number() OVER (ORDER BY b.brand_code) AS rn
  FROM brands b
  WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
)
INSERT INTO complaints (
  id, customer_id, order_id, brand_id, category, subject, description,
  status, assigned_to, closed_at, created_at, normalized_search_text
)
SELECT
  md5('dev-complaint-' || n)::uuid,
  md5('dev-customer-' || n)::uuid,
  md5('dev-order-' || n)::uuid,
  b.id,
  (ARRAY['FOOD_QUALITY','ORDER_ACCURACY','DELIVERY','SERVICE'])[((n - 1) % 4) + 1],
  'Development complaint ' || n,
  'Synthetic complaint content used only in the development environment.',
  CASE WHEN n <= 3 THEN 'OPEN' WHEN n <= 6 THEN 'IN_REVIEW' ELSE 'CLOSED' END,
  CASE WHEN n BETWEEN 4 AND 6 THEN
    (SELECT id FROM app_users WHERE lower(email) = 'admin@ikal.test') ELSE NULL END,
  CASE WHEN n > 6 THEN now() - make_interval(hours => n) ELSE NULL END,
  now() - make_interval(days => n),
  'development complaint ' || n
FROM generate_series(1, 8) g(n)
JOIN brand_rows b ON b.rn = ((n - 1) % 4) + 1
ON CONFLICT (id) DO UPDATE SET
  status = EXCLUDED.status, assigned_to = EXCLUDED.assigned_to,
  closed_at = EXCLUDED.closed_at, updated_at = now();

-- Recruitment.
INSERT INTO job_posts (
  id, ikal_company_id, title_en, title_ar, description_en, description_ar,
  requirements_en, requirements_ar, normalized_search_text,
  job_type, status, published_at, applications_open_at, applications_close_at
)
SELECT
  md5('dev-job-' || n)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  (ARRAY['Branch Supervisor','Kitchen Team Member','Customer Care Specialist','Development Intern','Temporary Project Assistant'])[n],
  (ARRAY['مشرف فرع','عضو فريق المطبخ','أخصائي خدمة العملاء','متدرب تجريبي','مساعد مشروع مؤقت'])[n],
  'Synthetic development vacancy description.',
  'وصف وظيفة تجريبي لبيئة التطوير.',
  (ARRAY[
    E'Two or more years in restaurant or cafe operations, including shift leadership.\nWorking knowledge of food safety, cash handling, and daily opening and closing controls.\nAbility to coach frontline teams, resolve guest concerns, and monitor operational performance.\nFluent Arabic with practical English communication and flexibility for weekend and evening shifts.',
    E'At least one year of commercial kitchen or food-preparation experience is preferred.\nBasic knowledge of food safety, hygiene, recipe execution, and portion control.\nAbility to work safely on foot for extended shifts and handle routine kitchen equipment.\nReliable teamwork, attention to detail, and availability for rotating shifts.',
    E'At least one year of customer-service experience in hospitality, retail, or digital ordering.\nClear spoken and written Arabic and English communication.\nComfort using ticketing or CRM tools and documenting customer interactions accurately.\nCalm problem-solving, respectful de-escalation, and responsible handling of customer information.',
    E'Current student or recent graduate in business, marketing, hospitality management, or a related field.\nWorking knowledge of spreadsheets, presentations, and online research.\nClear Arabic and English communication with confidence collaborating across teams.\nOrganized, curious, and able to complete agreed internship assignments on time.',
    E'Previous administrative or project-coordination experience is preferred.\nAbility to maintain schedules, action logs, spreadsheets, and project documents accurately.\nStrong organization, follow-through, and communication with multiple stakeholders.\nArabic and English communication and availability for the full temporary assignment.'
  ])[n],
  (ARRAY[
    E'خبرة لا تقل عن سنتين في تشغيل المطاعم أو المقاهي، تشمل قيادة الورديات.\nإلمام بسلامة الغذاء وإجراءات النقد وضوابط الافتتاح والإغلاق اليومية.\nالقدرة على توجيه فرق الخدمة ومعالجة ملاحظات الضيوف ومتابعة الأداء التشغيلي.\nإجادة العربية مع مهارة عملية في الإنجليزية والمرونة للعمل مساءً وفي عطلات نهاية الأسبوع.',
    E'يُفضل وجود خبرة لا تقل عن سنة في مطبخ تجاري أو تحضير الأطعمة.\nمعرفة أساسية بسلامة الغذاء والنظافة وتنفيذ الوصفات وضبط الحصص.\nالقدرة على العمل بأمان والوقوف لفترات ممتدة واستخدام معدات المطبخ المعتادة.\nالالتزام بالعمل الجماعي والدقة والمرونة للعمل بنظام الورديات.',
    E'خبرة لا تقل عن سنة في خدمة العملاء في الضيافة أو التجزئة أو الطلب الرقمي.\nمهارات واضحة في التواصل الشفهي والكتابي بالعربية والإنجليزية.\nالقدرة على استخدام أنظمة التذاكر أو إدارة علاقات العملاء وتوثيق التفاعلات بدقة.\nالهدوء في حل المشكلات واحتواء المواقف باحترام والتعامل المسؤول مع بيانات العملاء.',
    E'طالب حالي أو خريج حديث في إدارة الأعمال أو التسويق أو إدارة الضيافة أو تخصص ذي صلة.\nمعرفة عملية بجداول البيانات والعروض التقديمية والبحث عبر الإنترنت.\nتواصل واضح بالعربية والإنجليزية وثقة في التعاون مع فرق مختلفة.\nالتنظيم والفضول المهني والقدرة على إنجاز مهام التدريب المتفق عليها في الوقت المحدد.',
    E'يُفضل وجود خبرة سابقة في الأعمال الإدارية أو تنسيق المشاريع.\nالقدرة على تحديث الجداول الزمنية وسجلات المهام وجداول البيانات ومستندات المشروع بدقة.\nتنظيم قوي ومتابعة مستمرة وتواصل فعال مع أصحاب مصلحة متعددين.\nمهارات تواصل بالعربية والإنجليزية والتوفر طوال مدة التكليف المؤقت.'
  ])[n],
  'development vacancy ' || n,
  (ARRAY['FULL_TIME','PART_TIME','CONTRACT','INTERNSHIP','TEMPORARY'])[n],
  'PUBLISHED',
  now() - make_interval(days => n * 5),
  now() - make_interval(days => n * 5),
  now() + make_interval(days => 30 - n)
FROM generate_series(1, 5) g(n)
ON CONFLICT (id) DO UPDATE SET
  title_en = EXCLUDED.title_en, title_ar = EXCLUDED.title_ar,
  description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar,
  requirements_en = EXCLUDED.requirements_en, requirements_ar = EXCLUDED.requirements_ar,
  normalized_search_text = EXCLUDED.normalized_search_text,
  job_type = EXCLUDED.job_type, status = EXCLUDED.status,
  published_at = EXCLUDED.published_at, closed_at = NULL,
  applications_open_at = EXCLUDED.applications_open_at,
  applications_close_at = EXCLUDED.applications_close_at,
  updated_at = now();

-- Lifecycle cases share the same generic public-unavailable behavior.
-- Reserved nonexistent case (never inserted): ffffffff-ffff-ffff-ffff-ffffffffffff.
INSERT INTO job_posts (
  id, ikal_company_id, title_en, title_ar, description_en, description_ar,
  requirements_en, requirements_ar, normalized_search_text,
  job_type, status, published_at, closed_at,
  applications_open_at, applications_close_at
) VALUES
 (md5('dev-job-closed')::uuid, '00000000-0000-0000-0000-000000000001',
  'Closed Development Role', 'وظيفة تجريبية مغلقة',
  'Synthetic closed vacancy.', 'وظيفة اصطناعية مغلقة.',
  'Development-only requirements.', 'متطلبات للتطوير فقط.',
  'closed development role وظيفة تجريبية مغلقة', 'FULL_TIME', 'CLOSED',
  now()-interval '30 days', now()-interval '5 days',
  now()-interval '30 days', now()-interval '10 days'),
 (md5('dev-job-draft')::uuid, '00000000-0000-0000-0000-000000000001',
  'Draft Development Role', 'مسودة وظيفة تجريبية',
  'Synthetic unpublished vacancy.', 'وظيفة اصطناعية غير منشورة.',
  'Development-only requirements.', 'متطلبات للتطوير فقط.',
  'draft development role مسودة وظيفة تجريبية', 'CONTRACT', 'DRAFT', NULL, NULL,
  now()+interval '1 day', now()+interval '31 days')
ON CONFLICT (id) DO UPDATE SET
 title_en = EXCLUDED.title_en, title_ar = EXCLUDED.title_ar,
 description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar,
 requirements_en = EXCLUDED.requirements_en, requirements_ar = EXCLUDED.requirements_ar,
 normalized_search_text = EXCLUDED.normalized_search_text,
 job_type = EXCLUDED.job_type, status = EXCLUDED.status,
 published_at = EXCLUDED.published_at, closed_at = EXCLUDED.closed_at,
 applications_open_at = EXCLUDED.applications_open_at,
 applications_close_at = EXCLUDED.applications_close_at,
 deleted_at = NULL, deleted_by = NULL, updated_at = now();

INSERT INTO job_applications (
  id, ikal_company_id, job_post_id, applicant_name, applicant_email,
  applicant_phone, cover_letter, status, submitted_at
)
SELECT
  md5('dev-application-' || n)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  md5('dev-job-' || (((n - 1) % 3) + 1))::uuid,
  'Synthetic Applicant ' || n,
  'applicant' || n || '@dev.ikal.test',
  '+96651111' || lpad(n::text, 4, '0'),
  'Synthetic cover letter. No real applicant information.',
  (ARRAY['SUBMITTED','UNDER_REVIEW','SHORTLISTED','INTERVIEW','ACCEPTED','REJECTED'])[n],
  now() - make_interval(days => n)
FROM generate_series(1, 6) g(n)
ON CONFLICT (id) DO UPDATE SET
  status = EXCLUDED.status, updated_at = now();

-- Employees and HR requests.
WITH brand_rows AS (
  SELECT b.*, row_number() OVER (ORDER BY b.brand_code) AS rn
  FROM brands b
  WHERE b.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
)
INSERT INTO employees (
  id, ikal_company_id, legal_entity_id, brand_id, employee_number,
  full_name_en, full_name_ar, phone, email, hire_date, status,
  normalized_search_text
)
SELECT
  md5('dev-employee-' || n)::uuid,
  b.ikal_company_id,
  md5('dev-legal-' || b.brand_code)::uuid,
  b.id,
  'DEV-' || lpad(n::text, 4, '0'),
  'Development Employee ' || n,
  'موظف تطوير ' || n,
  '+96652222' || lpad(n::text, 4, '0'),
  'employee' || n || '@dev.ikal.test',
  current_date - (n * 45),
  CASE WHEN n = 8 THEN 'ON_LEAVE' ELSE 'ACTIVE' END,
  'development employee ' || n
FROM generate_series(1, 8) g(n)
JOIN brand_rows b ON b.rn = ((n - 1) % 4) + 1
ON CONFLICT (id) DO UPDATE SET
  full_name_en = EXCLUDED.full_name_en, full_name_ar = EXCLUDED.full_name_ar,
  status = EXCLUDED.status, normalized_search_text = EXCLUDED.normalized_search_text,
  updated_at = now();

INSERT INTO hr_requests (
  id, ikal_company_id, employee_id, type, title, description, status,
  reviewed_by, reviewed_at, created_at
)
SELECT
  md5('dev-hr-request-' || n)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  md5('dev-employee-' || n)::uuid,
  (ARRAY['ANNUAL_LEAVE','SICK_LEAVE','EMPLOYMENT_LETTER','DOCUMENT_REQUEST',
         'ANNUAL_LEAVE','SALARY_CERTIFICATE','OTHER','UNPAID_LEAVE'])[n],
  'Development HR request ' || n,
  'Synthetic HR request content for development.',
  CASE WHEN n <= 4 THEN 'PENDING' WHEN n <= 6 THEN 'APPROVED' ELSE 'REJECTED' END,
  CASE WHEN n > 4 THEN
    (SELECT id FROM app_users WHERE lower(email) = 'admin@ikal.test') ELSE NULL END,
  CASE WHEN n > 4 THEN now() - make_interval(hours => n) ELSE NULL END,
  now() - make_interval(days => n)
FROM generate_series(1, 8) g(n)
ON CONFLICT (id) DO UPDATE SET
  status = EXCLUDED.status, reviewed_by = EXCLUDED.reviewed_by,
  reviewed_at = EXCLUDED.reviewed_at, updated_at = now();

-- Read-only operational evidence.
INSERT INTO audit_events (
  id, ikal_company_id, actor_user_id, action, resource_type, resource_id,
  ip_address, user_agent, request_id, details_json, created_at
)
SELECT
  md5('dev-audit-' || n)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  (SELECT id FROM app_users WHERE lower(email) = 'admin@ikal.test'),
  (ARRAY['LOGIN_SUCCESS','ORDER_VIEWED','MENU_ITEM_UPDATED','HR_REQUEST_REVIEWED'])[((n - 1) % 4) + 1],
  (ARRAY['SESSION','ORDER','MENU_ITEM','HR_REQUEST'])[((n - 1) % 4) + 1],
  CASE ((n - 1) % 4) + 1
    WHEN 2 THEN md5('dev-order-' || (((n - 1) % 12) + 1))::uuid
    WHEN 3 THEN md5('dev-item-SHHALA-1')::uuid
    WHEN 4 THEN md5('dev-hr-request-' || (((n - 1) % 8) + 1))::uuid
    ELSE NULL END,
  '127.0.0.1', 'IFM Development Fixture',
  md5('dev-request-' || n)::uuid,
  jsonb_build_object('fixture', true, 'sequence', n),
  now() - make_interval(hours => n)
FROM generate_series(1, 20) g(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO security_events (
  id, ikal_company_id, actor_user_id, event_type, risk_level,
  ip_address, user_agent, request_id, created_at, resolved_at, resolved_by,
  details_json
)
SELECT
  md5('dev-security-' || n)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  (SELECT id FROM app_users WHERE lower(email) = 'admin@ikal.test'),
  (ARRAY['LOGIN_SUCCEEDED','LOGIN_FAILED','PERMISSION_CHANGED','SESSION_REVOKED'])[((n - 1) % 4) + 1],
  (ARRAY['LOW','MEDIUM','HIGH','LOW'])[((n - 1) % 4) + 1],
  '127.0.0.1', 'IFM Development Fixture',
  md5('dev-security-request-' || n)::uuid,
  now() - make_interval(hours => n * 3),
  CASE WHEN n IN (4, 8) THEN now() - make_interval(hours => n) ELSE NULL END,
  CASE WHEN n IN (4, 8) THEN
    (SELECT id FROM app_users WHERE lower(email) = 'admin@ikal.test') ELSE NULL END,
  jsonb_build_object('fixture', true, 'sequence', n)
FROM generate_series(1, 8) g(n)
ON CONFLICT (id) DO UPDATE SET
  risk_level = EXCLUDED.risk_level,
  resolved_at = EXCLUDED.resolved_at,
  resolved_by = EXCLUDED.resolved_by,
  details_json = EXCLUDED.details_json;

COMMIT;

SELECT 'legal_entities' AS dataset, count(*) AS rows FROM legal_entities WHERE commercial_registration_number LIKE 'DEV-CR-%'
UNION ALL SELECT 'outlets', count(*) FROM outlets WHERE id IN (SELECT md5('dev-outlet-' || brand_code)::uuid FROM brands)
UNION ALL SELECT 'kitchens', count(*) FROM kitchens WHERE id IN (SELECT md5('dev-kitchen-' || brand_code)::uuid FROM brands)
UNION ALL SELECT 'menus', count(*) FROM menus WHERE id IN (SELECT md5('dev-menu-' || brand_code)::uuid FROM brands)
UNION ALL SELECT 'menu_items', count(*) FROM menu_items WHERE id IN (
  SELECT md5('dev-item-' || brand_code || '-' || n)::uuid
  FROM brands CROSS JOIN generate_series(1,4) g(n)
)
UNION ALL SELECT 'customers', count(*) FROM customers WHERE email LIKE '%@dev.ikal.test'
UNION ALL SELECT 'blacklist_records', count(*) FROM customer_blacklist_records WHERE reason LIKE 'Synthetic development%'
UNION ALL SELECT 'orders', count(*) FROM orders WHERE id IN (SELECT md5('dev-order-' || n)::uuid FROM generate_series(1,12) g(n))
UNION ALL SELECT 'delivery_history', count(*) FROM order_status_history WHERE reason = 'Synthetic development delivery dispatch'
UNION ALL SELECT 'complaints', count(*) FROM complaints WHERE normalized_search_text LIKE 'development complaint%'
UNION ALL SELECT 'job_applications', count(*) FROM job_applications WHERE applicant_email LIKE '%@dev.ikal.test'
UNION ALL SELECT 'employees', count(*) FROM employees WHERE employee_number LIKE 'DEV-%'
UNION ALL SELECT 'hr_requests', count(*) FROM hr_requests WHERE title LIKE 'Development HR request%'
UNION ALL SELECT 'audit_events', count(*) FROM audit_events WHERE details_json @> '{"fixture":true}'
UNION ALL SELECT 'security_events', count(*) FROM security_events WHERE details_json @> '{"fixture":true}'
UNION ALL SELECT 'users', count(*) FROM app_users WHERE email = 'admin@ikal.test' OR email LIKE '%@dev.ikal.test'
UNION ALL SELECT 'roles', count(*) FROM roles WHERE status = 'ACTIVE'
UNION ALL SELECT 'permissions', count(*) FROM permissions
ORDER BY dataset;
