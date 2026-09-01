-- Dev-only delivery workforce for the canonical Luqma branch.
-- Keycloak subjects are fixed so the matching realm users can authenticate.

INSERT INTO roles (
    id, ikal_company_id, code, name_en, name_ar, status,
    created_at, updated_at, version)
VALUES (
    'd9d70000-0000-4000-8000-000000000001',
    '00000000-0000-0000-0000-000000000001',
    'delivery.courier', 'Delivery Courier', 'مندوب توصيل', 'ACTIVE',
    now(), now(), 0)
ON CONFLICT (ikal_company_id, code) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    status = EXCLUDED.status,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code IN (
    'brand.read', 'outlet.read', 'delivery.read', 'delivery.manage',
    'delivery.driver.read', 'delivery.task.read', 'delivery.task.update_status')
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'delivery.courier'
ON CONFLICT (role_id, permission_id) DO NOTHING;

INSERT INTO app_users (
    id, ikal_company_id, email, display_name, phone, user_type, status,
    mfa_enabled, failed_login_attempts, normalized_search_text,
    normalized_phone_search_text, created_at, updated_at, version)
VALUES
    ('d9d20000-0000-4000-8000-000000000001',
     '00000000-0000-0000-0000-000000000001',
     'courier.ahmed@dev.ikal.test', 'Ahmed Al-Qahtani', '+966590000101',
     'EMPLOYEE', 'ACTIVE', false, 0,
     'ahmed al-qahtani courier.ahmed@dev.ikal.test', '966590000101',
     now(), now(), 0),
    ('d9d20000-0000-4000-8000-000000000002',
     '00000000-0000-0000-0000-000000000001',
     'courier.khalid@dev.ikal.test', 'Khalid Al-Shahrani', '+966590000102',
     'EMPLOYEE', 'ACTIVE', false, 0,
     'khalid al-shahrani courier.khalid@dev.ikal.test', '966590000102',
     now(), now(), 0),
    ('d9d20000-0000-4000-8000-000000000003',
     '00000000-0000-0000-0000-000000000001',
     'courier.salem@dev.ikal.test', 'Salem Al-Omari', '+966590000103',
     'EMPLOYEE', 'ACTIVE', false, 0,
     'salem al-omari courier.salem@dev.ikal.test', '966590000103',
     now(), now(), 0)
ON CONFLICT (id) DO UPDATE SET
    email = EXCLUDED.email,
    display_name = EXCLUDED.display_name,
    phone = EXCLUDED.phone,
    user_type = EXCLUDED.user_type,
    status = EXCLUDED.status,
    normalized_search_text = EXCLUDED.normalized_search_text,
    normalized_phone_search_text = EXCLUDED.normalized_phone_search_text,
    updated_at = now();

INSERT INTO user_identities (
    id, user_id, provider, provider_subject, email, phone, verified, linked_at)
VALUES
    (md5('identity-courier-ahmed')::uuid,
     'd9d20000-0000-4000-8000-000000000001', 'LOCAL_PASSWORD',
     '044e1b51-8467-45f9-8996-0064d8ca5376',
     'courier.ahmed@dev.ikal.test', '+966590000101', true, now()),
    (md5('identity-courier-khalid')::uuid,
     'd9d20000-0000-4000-8000-000000000002', 'LOCAL_PASSWORD',
     'f3e02aec-df09-46b1-b411-fad5d3cc3bbc',
     'courier.khalid@dev.ikal.test', '+966590000102', true, now()),
    (md5('identity-courier-salem')::uuid,
     'd9d20000-0000-4000-8000-000000000003', 'LOCAL_PASSWORD',
     '34cd7c5d-d566-4cb7-beb0-27b1f1a07c16',
     'courier.salem@dev.ikal.test', '+966590000103', true, now())
ON CONFLICT (provider, provider_subject) DO UPDATE SET
    user_id = EXCLUDED.user_id,
    email = EXCLUDED.email,
    phone = EXCLUDED.phone,
    verified = true;

INSERT INTO employees (
    id, ikal_company_id, legal_entity_id, brand_id, employee_number,
    full_name_en, full_name_ar, phone, email, hire_date, status,
    normalized_search_text, created_at, updated_at, version)
VALUES
    ('d9d40000-0000-4000-8000-000000000001',
     '00000000-0000-0000-0000-000000000001',
     '45f92290-a928-40a2-d543-1fda29ce03d3',
     '00000000-0000-0000-0000-000000000104',
     'LQ-COURIER-001', 'Ahmed Al-Qahtani', 'أحمد القحطاني',
     '+966590000101', 'courier.ahmed@dev.ikal.test', DATE '2026-01-01',
     'ACTIVE', ikal_normalize_arabic_search(
         'أحمد القحطاني Ahmed Al-Qahtani LQ-COURIER-001'), now(), now(), 0),
    ('d9d40000-0000-4000-8000-000000000002',
     '00000000-0000-0000-0000-000000000001',
     '45f92290-a928-40a2-d543-1fda29ce03d3',
     '00000000-0000-0000-0000-000000000104',
     'LQ-COURIER-002', 'Khalid Al-Shahrani', 'خالد الشهراني',
     '+966590000102', 'courier.khalid@dev.ikal.test', DATE '2026-01-01',
     'ACTIVE', ikal_normalize_arabic_search(
         'خالد الشهراني Khalid Al-Shahrani LQ-COURIER-002'), now(), now(), 0),
    ('d9d40000-0000-4000-8000-000000000003',
     '00000000-0000-0000-0000-000000000001',
     '45f92290-a928-40a2-d543-1fda29ce03d3',
     '00000000-0000-0000-0000-000000000104',
     'LQ-COURIER-003', 'Salem Al-Omari', 'سالم العمري',
     '+966590000103', 'courier.salem@dev.ikal.test', DATE '2026-01-01',
     'ACTIVE', ikal_normalize_arabic_search(
         'سالم العمري Salem Al-Omari LQ-COURIER-003'), now(), now(), 0)
ON CONFLICT (id) DO UPDATE SET
    legal_entity_id = EXCLUDED.legal_entity_id,
    brand_id = EXCLUDED.brand_id,
    employee_number = EXCLUDED.employee_number,
    full_name_en = EXCLUDED.full_name_en,
    full_name_ar = EXCLUDED.full_name_ar,
    phone = EXCLUDED.phone,
    email = EXCLUDED.email,
    status = EXCLUDED.status,
    normalized_search_text = EXCLUDED.normalized_search_text,
    updated_at = now();

INSERT INTO employee_assignments (
    id, ikal_company_id, employee_id, legal_entity_id, brand_id, outlet_id,
    position_title_en, position_title_ar, start_date, status,
    created_at, updated_at, version)
SELECT md5('assignment-' || employee.id::text)::uuid,
       employee.ikal_company_id, employee.id, employee.legal_entity_id,
       employee.brand_id, '5b690f13-4151-66c3-99ea-efbf8f8e2aa5',
       'Delivery Courier', 'مندوب توصيل', DATE '2026-01-01', 'ACTIVE',
       now(), now(), 0
FROM employees employee
WHERE employee.id IN (
    'd9d40000-0000-4000-8000-000000000001',
    'd9d40000-0000-4000-8000-000000000002',
    'd9d40000-0000-4000-8000-000000000003')
ON CONFLICT (id) DO UPDATE SET
    outlet_id = EXCLUDED.outlet_id,
    position_title_en = EXCLUDED.position_title_en,
    position_title_ar = EXCLUDED.position_title_ar,
    status = EXCLUDED.status,
    updated_at = now();

INSERT INTO user_roles (
    id, user_id, role_id, created_at, updated_at, version)
SELECT md5('role-' || app_user.id::text)::uuid, app_user.id, role.id,
       now(), now(), 0
FROM app_users app_user
CROSS JOIN roles role
WHERE app_user.id IN (
    'd9d20000-0000-4000-8000-000000000001',
    'd9d20000-0000-4000-8000-000000000002',
    'd9d20000-0000-4000-8000-000000000003')
  AND role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'delivery.courier'
ON CONFLICT (user_id, role_id) DO UPDATE SET
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

INSERT INTO user_access_scopes (
    id, user_id, access_scope_id, created_at, updated_at, version)
SELECT md5('scope-' || app_user.id::text || '-' || scope.id::text)::uuid,
       app_user.id, scope.id, now(), now(), 0
FROM app_users app_user
CROSS JOIN access_scopes scope
WHERE app_user.id IN (
    'd9d20000-0000-4000-8000-000000000001',
    'd9d20000-0000-4000-8000-000000000002',
    'd9d20000-0000-4000-8000-000000000003')
  AND scope.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND scope.deleted_at IS NULL
  AND scope.scope_id IN (
      '00000000-0000-0000-0000-000000000001',
      '45f92290-a928-40a2-d543-1fda29ce03d3',
      '00000000-0000-0000-0000-000000000104',
      '5b690f13-4151-66c3-99ea-efbf8f8e2aa5',
      'be746a02-5312-263c-427f-2a55c6952c08')
ON CONFLICT (user_id, access_scope_id) DO UPDATE SET
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

INSERT INTO delivery_couriers (
    id, ikal_company_id, outlet_id, employee_id, user_id, code, display_name,
    whatsapp_number, vehicle_type, vehicle_registration, notes,
    auto_assignment_enabled, assignment_priority, max_active_deliveries,
    status, availability, created_at, updated_at, version)
VALUES
    ('d9d60000-0000-4000-8000-000000000001',
     '00000000-0000-0000-0000-000000000001',
     '5b690f13-4151-66c3-99ea-efbf8f8e2aa5',
     'd9d40000-0000-4000-8000-000000000001',
     'd9d20000-0000-4000-8000-000000000001',
     'LQ-COURIER-001', 'Ahmed Al-Qahtani', '+966590000101',
     'MOTORCYCLE', 'SYN-MOTO-101',
     'Synthetic Luqma courier for local delivery workflow testing.',
     true, 10, 2, 'ACTIVE', 'AVAILABLE', now(), now(), 0),
    ('d9d60000-0000-4000-8000-000000000002',
     '00000000-0000-0000-0000-000000000001',
     '5b690f13-4151-66c3-99ea-efbf8f8e2aa5',
     'd9d40000-0000-4000-8000-000000000002',
     'd9d20000-0000-4000-8000-000000000002',
     'LQ-COURIER-002', 'Khalid Al-Shahrani', '+966590000102',
     'CAR', 'SYN-CAR-102',
     'Synthetic Luqma courier for local delivery workflow testing.',
     true, 20, 3, 'ACTIVE', 'AVAILABLE', now(), now(), 0),
    ('d9d60000-0000-4000-8000-000000000003',
     '00000000-0000-0000-0000-000000000001',
     '5b690f13-4151-66c3-99ea-efbf8f8e2aa5',
     'd9d40000-0000-4000-8000-000000000003',
     'd9d20000-0000-4000-8000-000000000003',
     'LQ-COURIER-003', 'Salem Al-Omari', '+966590000103',
     'MOTORCYCLE', 'SYN-MOTO-103',
     'Synthetic Luqma courier for local delivery workflow testing.',
     true, 30, 2, 'ACTIVE', 'AVAILABLE', now(), now(), 0)
ON CONFLICT (id) DO UPDATE SET
    outlet_id = EXCLUDED.outlet_id,
    employee_id = EXCLUDED.employee_id,
    user_id = EXCLUDED.user_id,
    code = EXCLUDED.code,
    display_name = EXCLUDED.display_name,
    whatsapp_number = EXCLUDED.whatsapp_number,
    vehicle_type = EXCLUDED.vehicle_type,
    vehicle_registration = EXCLUDED.vehicle_registration,
    notes = EXCLUDED.notes,
    auto_assignment_enabled = EXCLUDED.auto_assignment_enabled,
    assignment_priority = EXCLUDED.assignment_priority,
    max_active_deliveries = EXCLUDED.max_active_deliveries,
    status = EXCLUDED.status,
    availability = EXCLUDED.availability,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

INSERT INTO delivery_carrier_zone_eligibility (
    id, ikal_company_id, carrier_id, zone_id, created_at)
SELECT md5('zone-' || carrier.id::text || '-' || zone.id::text)::uuid,
       carrier.ikal_company_id, carrier.id, zone.id, now()
FROM delivery_couriers carrier
JOIN delivery_zones zone
  ON zone.ikal_company_id = carrier.ikal_company_id
 AND zone.outlet_id = carrier.outlet_id
 AND zone.status = 'ACTIVE'
 AND zone.deleted_at IS NULL
WHERE carrier.id IN (
    'd9d60000-0000-4000-8000-000000000001',
    'd9d60000-0000-4000-8000-000000000002',
    'd9d60000-0000-4000-8000-000000000003')
ON CONFLICT (carrier_id, zone_id) DO NOTHING;
