-- SKB v3 section 9.4: keep the CEO role aligned with business permissions added
-- after the original CEO catalogue seed. Technical audit/security/system permissions
-- remain excluded, and no user-role assignment is created.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code IN (
    'crm.customer.sensitive.read',
    'hr.request.read',
    'hr.request.manage',
    'hr.employee.sensitive.update'
)
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'ceo'
ON CONFLICT (role_id, permission_id) DO NOTHING;
