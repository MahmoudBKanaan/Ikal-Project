-- The pre-v3.1 seed stored DEV_SUPER_ADMIN as dev.full.access. Keep that approved
-- compatibility alias until seed consumers have migrated to the canonical role code.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'system.dev.simulate'
WHERE lower(role.code) IN ('dev_super_admin', 'dev.full.access')
  AND role.status = 'ACTIVE' AND role.deleted_at IS NULL
ON CONFLICT DO NOTHING;
