-- Keep English offer-card descriptions compact at the mobile baseline width.
-- Arabic descriptions remain the authoritative, unchanged Arabic projection.
UPDATE public_offers
SET description_en = copy.description_en,
    updated_at = now()
FROM (VALUES
    ('HOT_COFFEE_8',       'Hot coffee for SAR 8.'),
    ('SPANISH_LATTE_14',   'Spanish latte for SAR 14.'),
    ('CLUB_SANDWICH_21',   'Club sandwich for SAR 21.'),
    ('MEAT_BURGER_24',     'Meat burger for SAR 24.'),
    ('CHICKEN_BURGER_22',  'Chicken burger for SAR 22.'),
    ('TIRAMISU_22',        'Tiramisu for SAR 22.'),
    ('CAESAR_SALAD_20',    'Caesar salad for SAR 20.'),
    ('MIXED_GRILL_69',     'Mixed grill for SAR 69.'),
    ('CHICKEN_BIRYANI_30', 'Chicken biryani for SAR 30.'),
    ('MARGHERITA_23',      'Margherita pizza for SAR 23.')
) AS copy(code, description_en)
WHERE public_offers.code = copy.code
  AND public_offers.deleted_at IS NULL;
