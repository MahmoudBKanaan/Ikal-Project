-- Canonical permission codes published by contracts/permissions.json.
INSERT INTO permissions (code, domain, resource, action, description_en)
VALUES
    ('customer.export', 'customer', 'customer', 'export', 'Export customer data'),
    ('customer.sensitive.read', 'customer', 'customer_sensitive', 'read', 'Read sensitive customer data')
ON CONFLICT (code) DO NOTHING;

-- Preserve grants previously attached to the deprecated crm.* aliases.
INSERT INTO role_permissions (role_id, permission_id)
SELECT rp.role_id, canonical.id
FROM role_permissions rp
JOIN permissions legacy ON legacy.id = rp.permission_id
JOIN permissions canonical ON canonical.code = CASE legacy.code
    WHEN 'crm.customer.export' THEN 'customer.export'
    WHEN 'crm.customer.sensitive.read' THEN 'customer.sensitive.read'
END
WHERE legacy.code IN ('crm.customer.export', 'crm.customer.sensitive.read')
ON CONFLICT DO NOTHING;
