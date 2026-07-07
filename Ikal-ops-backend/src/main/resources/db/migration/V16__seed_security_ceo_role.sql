INSERT INTO ikal_companies (
    id,
    name_en,
    name_ar,
    code,
    country_code,
    timezone,
    default_currency,
    status
)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Ikal Operations',
    'Ikal Operations',
    'IKAL',
    'SA',
    'Asia/Riyadh',
    'SAR',
    'ACTIVE'
)
ON CONFLICT (code) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    country_code = EXCLUDED.country_code,
    timezone = EXCLUDED.timezone,
    default_currency = EXCLUDED.default_currency,
    status = EXCLUDED.status,
    updated_at = now();

INSERT INTO permissions (code, domain, resource, action, description_en)
VALUES ('ikal.ceo', 'ikal', 'ceo', 'access', 'Ikal CEO Access')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    updated_at = now();

INSERT INTO roles (ikal_company_id, code, name_en, name_ar, status)
VALUES ('00000000-0000-0000-0000-000000000001', 'ceo', 'CEO', 'CEO', 'ACTIVE')
ON CONFLICT (ikal_company_id, code) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    status = EXCLUDED.status,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission
    ON permission.domain NOT IN ('audit', 'security', 'system')
   AND permission.code <> 'system.admin'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'ceo'
ON CONFLICT (role_id, permission_id) DO NOTHING;
