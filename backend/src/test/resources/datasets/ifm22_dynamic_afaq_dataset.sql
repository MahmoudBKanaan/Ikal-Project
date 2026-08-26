-- IFM-22 acceptance-only dataset. It deliberately lives outside production Flyway:
-- the canonical production portfolio remains the four brands defined by the KB.
INSERT INTO brands (
    id, ikal_company_id, name_en, name_ar, brand_code, brand_type,
    positioning, normalized_search_text, status
)
SELECT
    '00000000-0000-0000-0000-000000000105', id, 'Afaq', 'آفاق', 'AFAQ',
    'RESTAURANT', 'CORE', ikal_normalize_arabic_search('Afaq آفاق'), 'ACTIVE'
FROM ikal_companies WHERE code = 'IKAL';

INSERT INTO brand_destinations (
    id, brand_id, destination_type, url, label_en, label_ar, sort_order, status
)
VALUES (
    '00000000-0000-0000-0000-000000000115',
    '00000000-0000-0000-0000-000000000105', 'PUBLIC_SPA',
    'https://ikal.example/brands/afaq', 'Visit Afaq', 'زيارة آفاق', 10, 'ACTIVE'
);

INSERT INTO outlets (
    id, ikal_company_id, brand_id, name_en, name_ar, outlet_type,
    city_id, neighborhood_id, address_en, address_ar, latitude, longitude, status
)
SELECT
    '00000000-0000-0000-0000-000000000205', company.id,
    '00000000-0000-0000-0000-000000000105', 'Afaq Abha', 'آفاق أبها',
    'PHYSICAL_BRANCH', 'fce3fb95-1015-5b17-be7a-5c989d0ad603',
    '898679b3-4c27-5331-9f3c-821fb1dd40fb',
    'Abha City Center', 'وسط مدينة أبها', 18.216400, 42.505300, 'ACTIVE'
FROM ikal_companies company WHERE company.code = 'IKAL';

INSERT INTO kitchens (
    id, ikal_company_id, outlet_id, name_en, name_ar, kitchen_type,
    capacity_level, status
)
SELECT
    '00000000-0000-0000-0000-000000000305', company.id,
    '00000000-0000-0000-0000-000000000205', 'Afaq Main Kitchen',
    'مطبخ آفاق الرئيسي', 'BRAND_KITCHEN', 100, 'ACTIVE'
FROM ikal_companies company WHERE company.code = 'IKAL';

INSERT INTO kitchen_stations (id, kitchen_id, name_en, name_ar, sort_order, status)
VALUES (
    '00000000-0000-0000-0000-000000000315',
    '00000000-0000-0000-0000-000000000305', 'Preparation', 'التحضير', 10, 'ACTIVE'
);

INSERT INTO brand_kitchens (id, brand_id, kitchen_id, status, priority)
VALUES (
    '00000000-0000-0000-0000-000000000405',
    '00000000-0000-0000-0000-000000000105',
    '00000000-0000-0000-0000-000000000305', 'ACTIVE', 10
);

INSERT INTO menus (id, brand_id, name_en, name_ar, status)
VALUES (
    '00000000-0000-0000-0000-000000000505',
    '00000000-0000-0000-0000-000000000105', 'Afaq Menu', 'قائمة آفاق', 'ACTIVE'
);

INSERT INTO menu_categories (id, menu_id, name_en, name_ar, sort_order, status)
VALUES (
    '00000000-0000-0000-0000-000000000605',
    '00000000-0000-0000-0000-000000000505', 'Signature', 'الأطباق المميزة', 10, 'ACTIVE'
);

INSERT INTO menu_items (
    id, ikal_company_id, brand_id, menu_id, menu_category_id,
    display_name_en, display_name_ar, description_en, description_ar,
    estimated_prep_minutes, preparation_station, status
)
SELECT
    '00000000-0000-0000-0000-000000000705', company.id,
    '00000000-0000-0000-0000-000000000105',
    '00000000-0000-0000-0000-000000000505',
    '00000000-0000-0000-0000-000000000605',
    'Afaq Bowl', 'طبق آفاق', 'A backend-owned signature bowl.',
    'طبق آفاق المميز مُدار من الخادم.', 12, 'PREP', 'ACTIVE'
FROM ikal_companies company WHERE company.code = 'IKAL';

INSERT INTO menu_item_prices (
    id, menu_item_id, price, currency, tax_included, valid_from, status
)
VALUES (
    '00000000-0000-0000-0000-000000000805',
    '00000000-0000-0000-0000-000000000705', 24.0000, 'SAR', TRUE,
    DATE '2026-01-01', 'ACTIVE'
);

INSERT INTO pages (
    id, slug, title_en, title_ar, page_type, status, published_at,
    normalized_search_text
)
VALUES (
    '00000000-0000-0000-0000-000000000905', 'afaq-story',
    'Meet Afaq', 'تعرّف على آفاق', 'BRANDS', 'PUBLISHED', now(),
    ikal_normalize_arabic_search('Meet Afaq تعرّف على آفاق')
);
