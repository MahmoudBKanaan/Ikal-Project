-- SKB v3 section 9.4: CV access requires strong company-scoped recruitment permission.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES (
    'recruitment.application.read',
    'recruitment',
    'application',
    'read',
    'Read recruitment applications and CV files',
    'عرض طلبات التوظيف وملفات السيرة الذاتية'
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();

-- CEO receives business-wide access under the existing audited broad-access policy.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'recruitment.application.read'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'ceo'
ON CONFLICT (role_id, permission_id) DO NOTHING;
