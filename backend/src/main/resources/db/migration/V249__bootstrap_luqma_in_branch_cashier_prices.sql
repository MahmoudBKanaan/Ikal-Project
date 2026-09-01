-- Cashier-created orders use the IN_BRANCH sales channel. The restored Luqma
-- catalog only carried IKAL_APP prices, which made every otherwise available
-- item unsellable at the branch counter. Bootstrap the missing branch prices
-- from the currently approved app prices without replacing any price that was
-- explicitly configured for IN_BRANCH.
WITH channels AS (
    SELECT
        max(id::text) FILTER (WHERE code = 'IKAL_APP')::uuid AS app_channel_id,
        max(id::text) FILTER (WHERE code = 'IN_BRANCH')::uuid AS branch_channel_id
    FROM sales_channels
    WHERE deleted_at IS NULL
), source_prices AS (
    SELECT price.*, channels.branch_channel_id
    FROM menu_item_prices AS price
    JOIN menu_items AS item ON item.id = price.menu_item_id
    JOIN brands AS brand ON brand.id = item.brand_id
    CROSS JOIN channels
    WHERE brand.brand_code = 'LUQMA'
      AND item.status = 'ACTIVE'
      AND item.deleted_at IS NULL
      AND price.sales_channel_id = channels.app_channel_id
      AND price.outlet_id IS NOT NULL
      AND price.status = 'ACTIVE'
      AND price.deleted_at IS NULL
      AND channels.branch_channel_id IS NOT NULL
)
INSERT INTO menu_item_prices (
    id, menu_item_id, outlet_id, sales_channel_id, price, currency,
    tax_included, valid_from, valid_to, status,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-in-branch-cashier-price-' || source.id)::uuid,
    source.menu_item_id,
    source.outlet_id,
    source.branch_channel_id,
    source.price,
    source.currency,
    source.tax_included,
    source.valid_from,
    source.valid_to,
    'ACTIVE',
    now(),
    source.created_by,
    now(),
    source.updated_by,
    NULL,
    NULL,
    0
FROM source_prices AS source
WHERE NOT EXISTS (
    SELECT 1
    FROM menu_item_prices AS configured
    WHERE configured.menu_item_id = source.menu_item_id
      AND configured.outlet_id = source.outlet_id
      AND configured.sales_channel_id = source.branch_channel_id
      AND configured.status = 'ACTIVE'
      AND configured.deleted_at IS NULL
      AND daterange(configured.valid_from, configured.valid_to, '[]')
          && daterange(source.valid_from, source.valid_to, '[]')
)
ON CONFLICT (id) DO NOTHING;
