-- SKB v3: management contact-message reads expose sender PII and require explicit scope.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES (
    'content.contact_message.read',
    'content',
    'contact_message',
    'read',
    'Read and search public contact messages',
    'عرض رسائل التواصل العامة والبحث فيها'
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'content.contact_message.read'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'ceo'
ON CONFLICT (role_id, permission_id) DO NOTHING;
