-- SKB v3 file security: official legal-entity certificates require strong scoped access.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES (
    'legal_entity.certificate.read',
    'legal_entity',
    'certificate',
    'read',
    'Read legal entity certificates',
    'عرض شهادات الكيان القانوني'
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();

-- CEO receives audited business access. System Admin remains excluded from legal-sensitive access.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'legal_entity.certificate.read'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'ceo'
ON CONFLICT (role_id, permission_id) DO NOTHING;
