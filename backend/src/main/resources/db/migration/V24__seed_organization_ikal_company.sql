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
    'Ikal',
    'Ikal',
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
