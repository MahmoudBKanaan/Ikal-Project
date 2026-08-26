-- V171 — IFM completeness: operational document store, customer subresources
-- support indexes, and KB permission aliases. Does not reset data.
-- Authority: Knowledge Base v3.1 IFM-01..IFM-48 and §61.19–61.40.

CREATE TABLE IF NOT EXISTS management_documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID REFERENCES legal_entities(id),
    brand_id UUID REFERENCES brands(id),
    outlet_id UUID REFERENCES outlets(id),
    kitchen_id UUID REFERENCES kitchens(id),
    family VARCHAR(40) NOT NULL,
    document_type VARCHAR(40) NOT NULL,
    code VARCHAR(80),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    status VARCHAR(40) NOT NULL,
    customer_id UUID REFERENCES customers(id),
    employee_id UUID,
    order_id UUID REFERENCES orders(id),
    parent_id UUID REFERENCES management_documents(id),
    quantity NUMERIC(19,4),
    unit_price NUMERIC(19,4),
    amount NUMERIC(19,4),
    tax_amount NUMERIC(19,4),
    total_amount NUMERIC(19,4),
    currency CHAR(3) NOT NULL DEFAULT 'SAR',
    rate NUMERIC(9,6),
    notes TEXT,
    attributes JSONB NOT NULL DEFAULT '{}'::jsonb,
    issued_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_mgmt_docs_family CHECK (family IN (
        'PROMOTION','COUPON','COUPON_REDEMPTION','LOYALTY_RULE','LOYALTY_TIER',
        'LOYALTY_ADJUSTMENT','WALLET_ACCOUNT','WALLET_ADJUSTMENT','DELIVERY_ZONE',
        'DELIVERY_COURIER','DELIVERY','INVENTORY_ITEM','INVENTORY_LOCATION',
        'INVENTORY_MOVEMENT','INVENTORY_COUNT','PURCHASE_SUPPLIER','PURCHASE_ORDER',
        'GOODS_RECEIPT','WASTE_EVENT','ACCOUNT','ACCOUNTING_PERIOD','JOURNAL',
        'SALARY_PROFILE','PAYROLL_RUN','PAYROLL_ADVANCE','ATTENDANCE_SHIFT',
        'ATTENDANCE_RECORD','ATTENDANCE_CORRECTION','ONBOARDING','TERMINATION',
        'HR_REQUEST_MESSAGE','NOTIFICATION_SEND','NOTIFICATION_DELIVERY',
        'REPORT_RUN','REPORT_EXPORT','PRODUCT','AUTH_POLICY_NOTE'
    )),
    CONSTRAINT ck_mgmt_docs_names CHECK (btrim(name_en) <> '' AND btrim(name_ar) <> ''),
    CONSTRAINT ck_mgmt_docs_status CHECK (btrim(status) <> ''),
    CONSTRAINT ck_mgmt_docs_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_mgmt_docs_money_non_negative CHECK (
        (amount IS NULL OR amount >= 0)
        AND (tax_amount IS NULL OR tax_amount >= 0)
        AND (total_amount IS NULL OR total_amount >= 0)
        AND (unit_price IS NULL OR unit_price >= 0)
        AND (quantity IS NULL OR quantity >= 0)
    ),
    CONSTRAINT ck_mgmt_docs_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_mgmt_docs_version CHECK (version >= 0),
    CONSTRAINT ck_mgmt_docs_updated CHECK (updated_at >= created_at)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_mgmt_docs_company_family_code
    ON management_documents (ikal_company_id, family, lower(code))
    WHERE deleted_at IS NULL AND code IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_mgmt_docs_company_family
    ON management_documents (ikal_company_id, family, status)
    WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS ix_mgmt_docs_customer
    ON management_documents (customer_id)
    WHERE deleted_at IS NULL AND customer_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_mgmt_docs_order
    ON management_documents (order_id)
    WHERE deleted_at IS NULL AND order_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS report_definitions (
    code VARCHAR(80) PRIMARY KEY,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    catalogue VARCHAR(40) NOT NULL,
    permission_code VARCHAR(80) NOT NULL
);

INSERT INTO report_definitions (code, name_en, name_ar, catalogue, permission_code)
VALUES
    ('orders', 'Orders', 'الطلبات', 'orders', 'orders.order.read'),
    ('complaints', 'Complaints', 'الشكاوى', 'complaints', 'complaint.read'),
    ('recruitment', 'Recruitment', 'التوظيف', 'recruitment', 'recruitment.application.read'),
    ('hr', 'Human resources', 'الموارد البشرية', 'hr', 'hr.employee.read'),
    ('security', 'Security events', 'أحداث الأمان', 'security', 'audit.security.read'),
    ('finance', 'Finance', 'المالية', 'finance', 'vat.read'),
    ('inventory', 'Inventory', 'المخزون', 'inventory', 'inventory.manage')
ON CONFLICT (code) DO NOTHING;

INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES
    ('promotion.read', 'promotion', 'campaign', 'read', 'Read promotions and coupons', 'عرض العروض والكوبونات'),
    ('promotion.manage', 'promotion', 'campaign', 'manage', 'Manage promotions and coupons', 'إدارة العروض والكوبونات'),
    ('loyalty.manage', 'loyalty', 'rule', 'manage', 'Manage loyalty rules and tiers', 'إدارة قواعد ومستويات الولاء'),
    ('wallet.adjust', 'wallet', 'account', 'adjust', 'Adjust customer wallet balances', 'تعديل أرصدة المحفظة'),
    ('blacklist.manage', 'customer', 'blacklist', 'manage', 'Manage customer blacklist cases', 'إدارة حالات القائمة السوداء'),
    ('delivery.manage', 'delivery', 'task', 'manage', 'Manage delivery zones, couriers and tasks', 'إدارة مناطق وعمليات التوصيل'),
    ('inventory.manage', 'inventory', 'stock', 'manage', 'Manage inventory items, locations and movements', 'إدارة المخزون والحركات'),
    ('purchasing.manage', 'purchasing', 'order', 'manage', 'Manage suppliers, purchase orders and receipts', 'إدارة المشتريات والموردين'),
    ('waste.manage', 'waste', 'event', 'manage', 'Manage waste events', 'إدارة أحداث الهدر'),
    ('accounting.manage', 'accounting', 'ledger', 'manage', 'Manage accounts, periods and journals', 'إدارة الحسابات والقيود'),
    ('payroll.manage', 'payroll', 'run', 'manage', 'Manage salary profiles and payroll runs', 'إدارة الرواتب'),
    ('payroll.approve', 'payroll', 'run', 'approve', 'Approve payroll runs and advances', 'اعتماد مسيرات الرواتب'),
    ('hr.attendance.manage', 'hr', 'attendance', 'manage', 'Manage attendance shifts and corrections', 'إدارة الحضور والانصراف'),
    ('notification.template.manage', 'notification', 'template', 'manage', 'Manage notification templates', 'إدارة قوالب الإشعارات'),
    ('notification.send', 'notification', 'message', 'send', 'Send and retry notifications', 'إرسال الإشعارات وإعادة المحاولة'),
    ('integration.manage', 'integration', 'account', 'manage', 'Manage integration accounts and outbox', 'إدارة حسابات التكامل'),
    ('platform_order.manage', 'platform', 'order', 'manage', 'Manage platform order payloads', 'إدارة طلبات المنصات'),
    ('analytics.read', 'analytics', 'report', 'read', 'Read dashboards and reports', 'عرض التقارير ولوحات المعلومات'),
    ('product.manage', 'product', 'sku', 'manage', 'Manage products and SKUs', 'إدارة المنتجات'),
    ('organization.manage', 'organization', 'company', 'manage', 'Manage company settings', 'إدارة إعدادات الشركة'),
    ('security.read', 'security', 'policy', 'read', 'Read authentication policy', 'عرض سياسة المصادقة')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar;

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code IN (
    'promotion.read', 'promotion.manage', 'loyalty.manage', 'wallet.adjust',
    'blacklist.manage', 'delivery.manage', 'inventory.manage', 'purchasing.manage',
    'waste.manage', 'accounting.manage', 'payroll.manage', 'payroll.approve',
    'hr.attendance.manage', 'notification.template.manage', 'notification.send',
    'integration.manage', 'platform_order.manage', 'analytics.read', 'product.manage',
    'organization.manage', 'security.read', 'loyalty.account.read', 'loyalty.points.adjust',
    'notification.read', 'notification.manage', 'complaint.read', 'complaint.manage',
    'customer.manage', 'customer.read', 'crm.customer.export'
)
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code IN ('ceo', 'dev_super_admin', 'operations_manager', 'finance_manager', 'system_admin')
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- Development seed documents so every IFM family has a visible first record.
INSERT INTO management_documents (
    id, ikal_company_id, legal_entity_id, brand_id, family, document_type, code,
    name_en, name_ar, status, amount, tax_amount, total_amount, currency, notes, attributes
)
SELECT
    md5('mgmt-seed-' || family.code || '-' || brand.id::text)::uuid,
    brand.ikal_company_id,
    brand.legal_entity_id,
    brand.id,
    family.code,
    family.doc_type,
    family.seed_code,
    family.name_en,
    family.name_ar,
    family.status,
    family.amount,
    family.tax_amount,
    family.total_amount,
    'SAR',
    family.notes,
    family.attributes::jsonb
FROM brands brand
CROSS JOIN (VALUES
    ('PROMOTION', 'OFFER', 'WELCOME-10', 'Welcome offer', 'عرض ترحيبي', 'PUBLISHED', 10.0000, 0, 10.0000, '10 percent welcome discount', '{"discountPercent":"10.00"}'),
    ('LOYALTY_RULE', 'EARN', 'EARN-1', 'Earn one point per SAR', 'اكسب نقطة لكل ريال', 'ACTIVE', 1.0000, 0, 1.0000, 'Development earn rule', '{"pointsPerSar":"1"}'),
    ('LOYALTY_TIER', 'TIER', 'MEMBER', 'Member', 'عضو', 'ACTIVE', 0, 0, 0, 'Default loyalty tier', '{"threshold":"0"}'),
    ('DELIVERY_ZONE', 'ZONE', 'ABHA-CENTRE', 'Abha centre', 'وسط أبها', 'ACTIVE', 8.0000, 0, 8.0000, 'Development delivery zone', '{"kind":"RADIUS","radiusKm":"5"}'),
    ('INVENTORY_ITEM', 'ITEM', 'BUN-001', 'Burger bun', 'خبز برجر', 'ACTIVE', 0, 0, 0, 'Stock-keeping bun', '{"unit":"EA"}'),
    ('INVENTORY_LOCATION', 'LOCATION', 'MAIN-STORE', 'Main store', 'المخزن الرئيسي', 'ACTIVE', 0, 0, 0, 'Primary storage', '{}'),
    ('PURCHASE_SUPPLIER', 'SUPPLIER', 'SUP-001', 'Abha Produce', 'إنتاج أبها', 'ACTIVE', 0, 0, 0, 'Development supplier', '{}'),
    ('ACCOUNT', 'ASSET', '1000', 'Cash on hand', 'النقد في الصندوق', 'ACTIVE', 0, 0, 0, 'Development cash account', '{"normalBalance":"DEBIT"}'),
    ('ACCOUNTING_PERIOD', 'PERIOD', '2026-08', 'August 2026', 'أغسطس 2026', 'OPEN', 0, 0, 0, 'Open development period', '{"year":"2026","month":"8"}'),
    ('SALARY_PROFILE', 'PROFILE', 'STD-BASE', 'Standard base salary', 'راتب أساسي معياري', 'ACTIVE', 5000.0000, 0, 5000.0000, 'Synthetic salary profile', '{"synthetic":true}'),
    ('ATTENDANCE_SHIFT', 'SHIFT', 'DAY', 'Day shift', 'وردية نهارية', 'ACTIVE', 0, 0, 0, '09:00-17:00 Asia/Riyadh', '{"start":"09:00","end":"17:00"}')
) AS family(code, doc_type, seed_code, name_en, name_ar, status, amount, tax_amount, total_amount, notes, attributes)
WHERE brand.brand_code = 'LUQMA'
  AND brand.deleted_at IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM management_documents existing
      WHERE existing.ikal_company_id = brand.ikal_company_id
        AND existing.family = family.code
        AND existing.code = family.seed_code
        AND existing.deleted_at IS NULL
  );
