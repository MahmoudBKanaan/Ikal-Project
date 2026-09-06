-- Repair canonical Luqma offers whose compatibility target was refreshed while
-- the authoritative multi-item relation still referenced the superseded seed
-- catalog. Public offer rendering and checkout pricing both use this relation.
DELETE FROM promotion_menu_items target
USING public_offers offer, brands brand
WHERE target.promotion_id = offer.id
  AND offer.brand_id = brand.id
  AND brand.brand_code = 'LUQMA'
  AND offer.code IN (
    'HOT_COFFEE_8',
    'SPANISH_LATTE_14',
    'CLUB_SANDWICH_21',
    'MEAT_BURGER_24',
    'CHICKEN_BURGER_22',
    'TIRAMISU_22',
    'CAESAR_SALAD_20',
    'MIXED_GRILL_69',
    'CHICKEN_BIRYANI_30',
    'MARGHERITA_23'
  );

INSERT INTO promotion_menu_items (promotion_id, menu_item_id, sort_order)
SELECT offer.id, offer.menu_item_id, 0
FROM public_offers offer
JOIN brands brand ON brand.id = offer.brand_id
WHERE brand.brand_code = 'LUQMA'
  AND offer.status = 'PUBLISHED'
  AND offer.deleted_at IS NULL
  AND offer.menu_item_id IS NOT NULL
  AND offer.code IN (
    'HOT_COFFEE_8',
    'SPANISH_LATTE_14',
    'CLUB_SANDWICH_21',
    'MEAT_BURGER_24',
    'CHICKEN_BURGER_22',
    'TIRAMISU_22',
    'CAESAR_SALAD_20',
    'MIXED_GRILL_69',
    'CHICKEN_BIRYANI_30',
    'MARGHERITA_23'
  );
