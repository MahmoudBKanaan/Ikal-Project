UPDATE menu_item_prices AS price
SET tax_included = false,
    updated_at = CURRENT_TIMESTAMP
FROM menu_items AS item
JOIN brands AS brand ON brand.id = item.brand_id
JOIN sales_channels AS channel ON channel.code = 'IKAL_APP'
WHERE price.menu_item_id = item.id
  AND price.sales_channel_id = channel.id
  AND brand.brand_code = 'LUQMA'
  AND price.tax_included = true;
