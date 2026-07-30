-- SKB 9.3 / 29.2: raw external payload access requires a dedicated least-privilege permission.
-- Deliberately not assigned to any default role, including system.admin.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES ('integration.payload.raw.read', 'integration', 'payload_raw', 'read',
        'Read restricted raw integration payloads', 'عرض حمولات التكامل الخام المقيدة')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();
