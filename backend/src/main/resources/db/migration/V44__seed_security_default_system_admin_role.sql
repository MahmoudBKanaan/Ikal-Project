-- SKB v3 §9.4: System Admin receives explicit technical permissions only.
-- Financial, payroll, HR-sensitive, order, payment, and customer permissions are excluded.
INSERT INTO roles (ikal_company_id, code, name_en, name_ar, status)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'system.admin',
    'System Admin',
    'مدير النظام',
    'ACTIVE'
)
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
        'audit.event.read',
        'audit.security_event.read',
        'security.permission.manage',
        'security.permission.read',
        'security.role.manage',
        'security.role.read',
        'security.scope.manage',
        'security.scope.read',
        'security.user.manage',
        'security.user.read',
        'config.manage',
        'config.read',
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
