-- Align the management audit API and IFM route guard with one stable permission code.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES ('audit.read', 'audit', 'event', 'read', 'Read audit events', 'عرض أحداث التدقيق')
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
JOIN permissions permission ON permission.code = 'audit.read'
WHERE role.code = 'system.admin'
ON CONFLICT (role_id, permission_id) DO NOTHING;
