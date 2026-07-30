-- SKB v3 §9.3 / §9.4 / §16.7: canonical company-level authorization scope.
INSERT INTO access_scopes (
    id,
    ikal_company_id,
    scope_type,
    scope_id,
    name_en,
    name_ar
)
VALUES (
    '00000000-0000-0000-0000-000000000201',
    '00000000-0000-0000-0000-000000000001',
    'IKAL_COMPANY',
    '00000000-0000-0000-0000-000000000001',
    'Ikal Company',
    'شركة إكال'
)
ON CONFLICT (ikal_company_id, scope_type, scope_id) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();
