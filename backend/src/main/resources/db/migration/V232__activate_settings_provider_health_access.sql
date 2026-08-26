-- KB §20 / IFM-40: canonical read authority for provider health and
-- non-secret integration configuration. Management implies read for existing
-- assignments, while future roles may receive read without mutation access.
INSERT INTO permissions (
    code, domain, resource, action, description_en, description_ar
)
VALUES (
    'integration.read', 'integration', 'provider', 'read',
    'Read integration provider health and non-secret configuration',
    'عرض صحة مزودي التكامل والإعدادات غير السرية'
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar;

INSERT INTO role_permissions (role_id, permission_id)
SELECT DISTINCT existing.role_id, canonical.id
FROM role_permissions existing
JOIN permissions granted ON granted.id = existing.permission_id
JOIN permissions canonical ON canonical.code = 'integration.read'
WHERE granted.code IN (
    'integration.manage',
    'integration.account.read',
    'integration.account.manage',
    'integration.provider.read',
    'integration.provider.manage'
)
ON CONFLICT (role_id, permission_id) DO NOTHING;
