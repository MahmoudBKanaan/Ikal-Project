-- Luqma checkout applies Saudi VAT server-side. Global prices were omitted by
-- V154 because they do not carry the IKAL_APP sales-channel id.
UPDATE menu_item_prices AS price
SET tax_included = false,
    updated_at = CURRENT_TIMESTAMP
FROM menu_items AS item
JOIN brands AS brand ON brand.id = item.brand_id
WHERE price.menu_item_id = item.id
  AND brand.brand_code = 'LUQMA'
  AND price.tax_included = true
  AND price.deleted_at IS NULL;
