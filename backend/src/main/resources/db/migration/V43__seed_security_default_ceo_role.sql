-- SKB v3 §9.4: CEO receives company-wide business permissions but remains audited.
-- Technical security/system/audit administration is deliberately excluded.
INSERT INTO roles (ikal_company_id, code, name_en, name_ar, status)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'ceo',
    'CEO',
    'الرئيس التنفيذي',
    'ACTIVE'
)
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
