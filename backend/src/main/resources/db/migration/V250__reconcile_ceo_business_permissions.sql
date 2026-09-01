-- Keep the seeded CEO role aligned with business permissions introduced after
-- the original role seed while preserving the technical-administration boundary.
DELETE FROM role_permissions role_permission
USING roles role, ikal_companies company, permissions permission
WHERE role_permission.role_id = role.id
  AND role_permission.permission_id = permission.id
  AND company.id = role.ikal_company_id
  AND company.code = 'IKAL'
  AND role.code = 'ceo'
  AND (
      permission.domain IN ('audit', 'security', 'system')
      OR permission.code = 'system.admin'
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN ikal_companies company ON company.id = role.ikal_company_id
JOIN permissions permission
  ON permission.domain NOT IN ('audit', 'security', 'system')
 AND permission.code <> 'system.admin'
 AND permission.code <> 'integration.payload.raw.read'
WHERE company.code = 'IKAL'
  AND role.code = 'ceo'
  AND role.deleted_at IS NULL
  AND permission.deleted_at IS NULL
ON CONFLICT (role_id, permission_id) DO NOTHING;
