INSERT INTO ikal_companies (
    id,
    name_en,
    name_ar,
    code,
    country_code,
    timezone,
    default_currency,
    status
)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Ikal Operations',
    'Ikal Operations',
    'IKAL',
    'SA',
    'Asia/Riyadh',
    'SAR',
    'ACTIVE'
)
ON CONFLICT (code) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    country_code = EXCLUDED.country_code,
    timezone = EXCLUDED.timezone,
    default_currency = EXCLUDED.default_currency,
    status = EXCLUDED.status,
    updated_at = now();

INSERT INTO permissions (code, domain, resource, action, description_en)
VALUES ('system.admin', 'system', 'admin', 'access', 'System Admin Access')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    updated_at = now();

INSERT INTO roles (ikal_company_id, code, name_en, name_ar, status)
VALUES ('00000000-0000-0000-0000-000000000001', 'system.admin', 'System Admin', 'System Admin', 'ACTIVE')
ON CONFLICT (ikal_company_id, code) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    status = EXCLUDED.status,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission
    ON permission.code IN (
        'system.admin',
        'audit.security.read',
        'security.permission.manage',
        'security.permission.read',
        'security.role.manage',
        'security.role.read',
        'security.scope.manage',
        'security.scope.read',
        'security.user.manage',
        'security.user.read',
        'organization.company.manage',
        'organization.company.read',
        'platform.sales_channel.manage',
        'platform.sales_channel.read',
        'integration.provider.manage',
        'integration.provider.read',
        'integration.webhook.read',
        'zatca.profile.manage',
        'zatca.profile.read',
        'zatca.submission.read',
        'zatca.submission.retry',
        'attendance.device.manage',
        'attendance.device.read',
        'attendance.raw_event.read',
        'social.account.connect',
        'social.account.read',
        'analytics.metric_definition.manage',
        'analytics.metric_definition.read'
    )
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code = 'system.admin'
ON CONFLICT (role_id, permission_id) DO NOTHING;
