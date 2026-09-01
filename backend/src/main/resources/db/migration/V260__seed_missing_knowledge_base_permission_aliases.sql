-- Complete the small set of Knowledge Base permission aliases that are used by
-- runtime authorization and the generated OpenAPI contract but were absent from
-- the database catalogue.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES
    ('accounting.read', 'accounting', 'accounting', 'read', 'Read accounting', 'قراءة المحاسبة'),
    ('complaint.reply', 'complaint', 'complaint', 'reply', 'Reply to complaints', 'الرد على الشكاوى'),
    ('file.sensitive.download', 'file', 'sensitive', 'download', 'Download sensitive files', 'تنزيل الملفات الحساسة'),
    ('inventory.read', 'inventory', 'inventory', 'read', 'Read inventory', 'قراءة المخزون'),
    ('loyalty.read', 'loyalty', 'loyalty', 'read', 'Read loyalty configuration', 'قراءة إعدادات الولاء'),
    ('orders.refund.request', 'orders', 'refund', 'request', 'Request order refunds', 'طلب استرداد الطلبات'),
    ('organization.read', 'organization', 'organization', 'read', 'Read organization', 'قراءة الهيكل التنظيمي'),
    ('payment.refund', 'payment', 'refund', 'execute', 'Execute payment refunds', 'تنفيذ استرداد المدفوعات'),
    ('payroll.read', 'payroll', 'payroll', 'read', 'Read payroll', 'قراءة الرواتب'),
    ('purchasing.read', 'purchasing', 'purchasing', 'read', 'Read purchasing', 'قراءة المشتريات'),
    ('security.session.revoke', 'security', 'session', 'revoke', 'Revoke sessions', 'إلغاء الجلسات')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

-- CEO roles receive the business aliases. Technical administration stays
-- intentionally separate from operational and financial authority.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
CROSS JOIN permissions permission
WHERE lower(role.code) IN ('ceo', 'ikal.ceo')
  AND role.status = 'ACTIVE'
  AND role.deleted_at IS NULL
  AND permission.code IN (
      'accounting.read',
      'complaint.reply',
      'file.sensitive.download',
      'inventory.read',
      'loyalty.read',
      'orders.refund.request',
      'organization.read',
      'payment.refund',
      'payroll.read',
      'purchasing.read'
  )
ON CONFLICT (role_id, permission_id) DO UPDATE SET
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

-- System administrators receive only the technical alias introduced here.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
CROSS JOIN permissions permission
WHERE lower(role.code) IN ('system.admin', 'system_admin')
  AND role.status = 'ACTIVE'
  AND role.deleted_at IS NULL
  AND permission.code = 'security.session.revoke'
ON CONFLICT (role_id, permission_id) DO UPDATE SET
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

-- Development full-access roles remain exhaustive for integrated local testing.
INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
CROSS JOIN permissions permission
WHERE lower(role.code) IN ('dev_super_admin', 'dev.full.access')
  AND role.status = 'ACTIVE'
  AND role.deleted_at IS NULL
  AND permission.code IN (
      'accounting.read',
      'complaint.reply',
      'file.sensitive.download',
      'inventory.read',
      'loyalty.read',
      'orders.refund.request',
      'organization.read',
      'payment.refund',
      'payroll.read',
      'purchasing.read',
      'security.session.revoke'
  )
ON CONFLICT (role_id, permission_id) DO UPDATE SET
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();
