INSERT INTO permissions (
    code, domain, resource, action, description_en, description_ar,
    created_at, updated_at, version
)
VALUES (
    'crm.customer.sensitive.read',
    'crm',
    'customer',
    'sensitive_read',
    'Read sensitive customer fields',
    'عرض بيانات العملاء الحساسة',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    0
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = CURRENT_TIMESTAMP;

-- Deliberately no role grant: sensitive customer access must be explicitly assigned.
