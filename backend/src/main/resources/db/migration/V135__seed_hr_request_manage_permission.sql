INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES ('hr.request.manage', 'hr', 'request', 'manage',
        'Approve and reject HR requests', 'الموافقة على طلبات الموارد البشرية ورفضها')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();
