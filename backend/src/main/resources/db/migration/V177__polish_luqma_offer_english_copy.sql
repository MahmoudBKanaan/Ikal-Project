-- Keep the authoritative English Luqma offer projection concise and natural.
-- Arabic content is intentionally unchanged.
UPDATE public_offers
SET title_en = copy.title_en,
    description_en = copy.description_en,
    updated_at = now()
FROM (VALUES
    ('HOT_COFFEE_8',       'Hot Coffee Offer',       'Enjoy a hot coffee for SAR 8.'),
    ('SPANISH_LATTE_14',   'Spanish Latte Offer',    'Enjoy a Spanish latte for SAR 14.'),
    ('CLUB_SANDWICH_21',   'Club Sandwich Offer',    'Enjoy a club sandwich for SAR 21.'),
    ('MEAT_BURGER_24',     'Meat Burger Offer',      'Enjoy a meat burger for SAR 24.'),
    ('CHICKEN_BURGER_22',  'Chicken Burger Offer',   'Enjoy a chicken burger for SAR 22.'),
    ('TIRAMISU_22',        'Tiramisu Offer',         'Enjoy tiramisu for SAR 22.'),
    ('CAESAR_SALAD_20',    'Caesar Salad Offer',     'Enjoy a Caesar salad for SAR 20.'),
    ('MIXED_GRILL_69',     'Mixed Grill Offer',      'Enjoy a mixed grill for SAR 69.'),
    ('CHICKEN_BIRYANI_30', 'Chicken Biryani Offer',  'Enjoy chicken biryani for SAR 30.'),
    ('MARGHERITA_23',      'Margherita Pizza Offer', 'Enjoy a Margherita pizza for SAR 23.')
) AS copy(code, title_en, description_en)
WHERE public_offers.code = copy.code
  AND public_offers.deleted_at IS NULL;
