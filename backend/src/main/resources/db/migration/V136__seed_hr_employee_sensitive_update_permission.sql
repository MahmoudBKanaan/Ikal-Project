-- SKB v3 sections 9.3 and 16.4: sensitive HR writes require an exact strong permission.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES ('hr.employee.sensitive.update', 'hr', 'employee_sensitive', 'update',
        'Update sensitive employee data', 'تحديث بيانات الموظف الحساسة')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();
