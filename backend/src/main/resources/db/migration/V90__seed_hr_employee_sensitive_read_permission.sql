-- SKB v3 section 9.4: employee-document access requires HR-sensitive scoped permission.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES (
    'hr.employee.sensitive.read',
    'hr',
    'employee',
    'sensitive_read',
    'Read sensitive employee records and documents',
    'عرض بيانات الموظفين الحساسة ومستنداتهم'
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();

-- CEO receives audited business access. System Admin remains excluded from HR-sensitive access.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'hr.employee.sensitive.read'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'ceo'
ON CONFLICT (role_id, permission_id) DO NOTHING;
