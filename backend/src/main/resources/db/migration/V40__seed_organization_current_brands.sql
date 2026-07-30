-- SKB v3 §1.2 / §4 / §18.3: current brands are seed data, never hard-coded business rules.
-- The optional legal_entity_id is deliberately left unchanged by conflict updates.
INSERT INTO brands (
    id,
    ikal_company_id,
    name_en,
    name_ar,
    brand_code,
    brand_type,
    positioning,
    normalized_search_text,
    status
)
VALUES
    (
        '00000000-0000-0000-0000-000000000101',
        (SELECT id FROM ikal_companies WHERE code = 'IKAL'),
        'SH’Hala',
        'شهالة',
        'SHHALA',
        'RESTAURANT',
        'CORE',
        ikal_normalize_arabic_search('شهالة SH’Hala'),
        'ACTIVE'
    ),
    (
        '00000000-0000-0000-0000-000000000102',
        (SELECT id FROM ikal_companies WHERE code = 'IKAL'),
        'SHabab',
        'شباب',
        'SHABAB',
        'RESTAURANT',
        'CORE',
        ikal_normalize_arabic_search('شباب SHabab'),
        'ACTIVE'
    ),
    (
        '00000000-0000-0000-0000-000000000103',
        (SELECT id FROM ikal_companies WHERE code = 'IKAL'),
        'CheesyPal',
        'تشيزي بال',
        'CHEESYPAL',
        'RESTAURANT',
        'VALUE',
        ikal_normalize_arabic_search('تشيزي بال CheesyPal'),
        'ACTIVE'
    ),
    (
        '00000000-0000-0000-0000-000000000104',
        (SELECT id FROM ikal_companies WHERE code = 'IKAL'),
        'Luqma',
        'لقمة',
        'LUQMA',
        'RESTAURANT',
        'PREMIUM',
        ikal_normalize_arabic_search('لقمة Luqma'),
        'ACTIVE'
    )
ON CONFLICT (brand_code) DO UPDATE SET
    ikal_company_id = EXCLUDED.ikal_company_id,
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    brand_type = EXCLUDED.brand_type,
    positioning = EXCLUDED.positioning,
    normalized_search_text = EXCLUDED.normalized_search_text,
    status = EXCLUDED.status,
    updated_at = now();
