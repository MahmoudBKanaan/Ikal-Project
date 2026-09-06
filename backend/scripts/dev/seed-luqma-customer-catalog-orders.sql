\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
  IF current_database() NOT IN ('ikal_ops_dev', 'ikal_ops_demo') THEN
    RAISE EXCEPTION 'Refusing to seed customer catalog orders outside ikal_ops_dev (current: %)',
      current_database();
  END IF;
END $$;

CREATE TEMP TABLE catalog_order_header (
  order_key TEXT PRIMARY KEY,
  status TEXT NOT NULL,
  order_type TEXT NOT NULL,
  item_status TEXT NOT NULL,
  payment_status TEXT NOT NULL,
  payment_method TEXT NOT NULL,
  placed_hours_ago INTEGER NOT NULL,
  note TEXT
) ON COMMIT DROP;

CREATE TEMP TABLE catalog_order_line (
  order_key TEXT NOT NULL,
  menu_item_id UUID NOT NULL,
  quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 999)
) ON COMMIT DROP;

CREATE TEMP TABLE catalog_order_history (
  order_key TEXT NOT NULL,
  seq INTEGER NOT NULL,
  from_status TEXT NOT NULL,
  to_status TEXT NOT NULL,
  minutes_after_place INTEGER NOT NULL,
  reason TEXT
) ON COMMIT DROP;

INSERT INTO catalog_order_header VALUES
  ('completed-1', 'COMPLETED', 'PICKUP', 'COMPLETED', 'CAPTURED', 'MADA', 26,
   'Completed pickup from the live Luqma catalog'),
  ('completed-2', 'COMPLETED', 'PICKUP', 'COMPLETED', 'CAPTURED', 'CARD', 30,
   'Completed grill and dessert pickup'),
  ('completed-3', 'COMPLETED', 'PICKUP', 'COMPLETED', 'CAPTURED', 'MADA', 40,
   'Completed sandwich pickup'),
  ('completed-4', 'COMPLETED', 'DELIVERY', 'COMPLETED', 'CAPTURED', 'APPLE_PAY', 50,
   'Completed delivery to the customer Abha address'),
  ('completed-5', 'COMPLETED', 'PICKUP', 'COMPLETED', 'CAPTURED', 'CASH', 55,
   'Completed coffee and dessert pickup'),
  ('current-placed', 'PLACED', 'PICKUP', 'PENDING', 'AUTHORIZED', 'CARD', 1,
   NULL),
  ('current-accepted', 'ACCEPTED', 'PICKUP', 'CONFIRMED', 'AUTHORIZED', 'MADA', 2,
   NULL),
  ('current-kitchen', 'SENT_TO_KITCHEN', 'PICKUP', 'CONFIRMED', 'CAPTURED', 'CARD', 3,
   NULL),
  ('current-preparing', 'PREPARING', 'PICKUP', 'PREPARING', 'CAPTURED', 'MADA', 4,
   'Kitchen is preparing this order'),
  ('current-ready', 'READY', 'PICKUP', 'READY', 'CAPTURED', 'CARD', 5,
   NULL),
  ('current-delivery', 'OUT_FOR_DELIVERY', 'DELIVERY', 'READY', 'CAPTURED', 'STC_PAY', 6,
   NULL),
  ('cancelled-early', 'CANCELLED', 'PICKUP', 'CANCELLED', 'CANCELLED', 'CARD', 8,
   'Cancelled before kitchen'),
  ('cancelled-preparing', 'CANCELLED', 'PICKUP', 'CANCELLED', 'CANCELLED', 'MADA', 12,
   'Cancelled while preparing');

INSERT INTO catalog_order_line VALUES
  ('completed-1', 'b4dad153-81eb-0d02-2c67-957e01222668', 1),
  ('completed-1', 'e0754ecc-98ca-2897-7fa6-26ef6e6612a4', 1),
  ('completed-1', 'c030e99f-9aed-170c-292a-34195a8d5bf6', 2),
  ('completed-2', '3e86008a-cabd-6af8-06de-6e96a213a642', 1),
  ('completed-2', '258c3ab2-0602-1631-2010-9572c46805db', 1),
  ('completed-2', 'c3e29601-70e2-5a59-dc69-f7d053d0e28c', 1),
  ('completed-3', '73737389-cb25-a36f-5510-7a7668153b1b', 1),
  ('completed-3', '60e6b949-0abf-0ed9-9f63-8846a071dab9', 1),
  ('completed-3', 'ff69911c-b7ac-9663-7638-df1265c724de', 1),
  ('completed-4', 'c5108c61-13d2-b52d-0d50-a2b4a0b78044', 1),
  ('completed-4', '7131a061-d2d3-5c38-83f6-e2325fd48c0e', 1),
  ('completed-4', '91d2f7ae-e330-42d4-325b-d1c0af04b7af', 2),
  ('completed-5', 'e7a4ab10-bc10-dc35-4671-9599a0c131fa', 1),
  ('completed-5', '068407ee-dc42-f5f7-281d-d51051185dc5', 1),
  ('completed-5', '9dbbd30f-bff5-3214-fc66-625849911c6a', 1),
  ('current-placed', '9b9081d7-a3f2-c201-39da-dcb8705f1c67', 1),
  ('current-placed', '346b0c54-3433-1038-d792-56b884999dcb', 2),
  ('current-accepted', 'eb36b04b-2c99-be9a-b846-da4b7db4e2f7', 1),
  ('current-accepted', '684d713e-6f64-0d73-cfc8-4635aa4661b2', 1),
  ('current-kitchen', '9dc62f38-8534-c5d9-f2a5-00de57926734', 1),
  ('current-kitchen', 'c90d4d3f-762c-5221-9205-c2e085267738', 1),
  ('current-kitchen', '18ffad9d-b7b1-dcc1-8013-8fcad967a856', 1),
  ('current-preparing', '2b104454-9d5e-73c7-9b9d-9dff2fac8d2a', 1),
  ('current-preparing', '0f5e8329-8b41-0d79-d675-bfa38b37ba08', 1),
  ('current-preparing', 'd802437f-de53-05e2-2208-d00447ac1003', 1),
  ('current-ready', '05277544-2d8a-0bbe-0cbf-e7a7a323f457', 1),
  ('current-ready', '60e6b949-0abf-0ed9-9f63-8846a071dab9', 1),
  ('current-ready', '505cf42d-a70b-7af7-2384-423e1f750fe9', 1),
  ('current-delivery', '44f617a0-52a6-0961-e494-80d792d8778a', 1),
  ('current-delivery', '74e939da-1d24-aeb3-bd5a-b9847d0ad37e', 1),
  ('current-delivery', '9efa551e-688d-fe3b-eb79-aef0d4e12584', 1),
  ('cancelled-early', '979cd4c0-0092-62a0-599c-5799c379c56f', 1),
  ('cancelled-early', '5e85c85c-3c40-0db1-7cb5-cdada0eb6985', 1),
  ('cancelled-preparing', '37abc98d-077f-50b7-992a-46e2110bc2df', 1),
  ('cancelled-preparing', '133fb113-7f38-8382-2fcf-1b15b9ea9f84', 1);

INSERT INTO catalog_order_history VALUES
  ('completed-1', 1, 'PLACED', 'ACCEPTED', 8, NULL),
  ('completed-1', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 14, NULL),
  ('completed-1', 3, 'SENT_TO_KITCHEN', 'PREPARING', 22, NULL),
  ('completed-1', 4, 'PREPARING', 'READY', 48, NULL),
  ('completed-1', 5, 'READY', 'COMPLETED', 62, NULL),
  ('completed-2', 1, 'PLACED', 'ACCEPTED', 6, NULL),
  ('completed-2', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 12, NULL),
  ('completed-2', 3, 'SENT_TO_KITCHEN', 'PREPARING', 20, NULL),
  ('completed-2', 4, 'PREPARING', 'READY', 50, NULL),
  ('completed-2', 5, 'READY', 'COMPLETED', 70, NULL),
  ('completed-3', 1, 'PLACED', 'ACCEPTED', 5, NULL),
  ('completed-3', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 11, NULL),
  ('completed-3', 3, 'SENT_TO_KITCHEN', 'PREPARING', 18, NULL),
  ('completed-3', 4, 'PREPARING', 'READY', 35, NULL),
  ('completed-3', 5, 'READY', 'COMPLETED', 48, NULL),
  ('completed-4', 1, 'PLACED', 'ACCEPTED', 7, NULL),
  ('completed-4', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 13, NULL),
  ('completed-4', 3, 'SENT_TO_KITCHEN', 'PREPARING', 25, NULL),
  ('completed-4', 4, 'PREPARING', 'READY', 52, NULL),
  ('completed-4', 5, 'READY', 'OUT_FOR_DELIVERY', 60, NULL),
  ('completed-4', 6, 'OUT_FOR_DELIVERY', 'COMPLETED', 88, NULL),
  ('completed-5', 1, 'PLACED', 'ACCEPTED', 4, NULL),
  ('completed-5', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 9, NULL),
  ('completed-5', 3, 'SENT_TO_KITCHEN', 'PREPARING', 16, NULL),
  ('completed-5', 4, 'PREPARING', 'READY', 28, NULL),
  ('completed-5', 5, 'READY', 'COMPLETED', 40, NULL),
  ('current-accepted', 1, 'PLACED', 'ACCEPTED', 6, NULL),
  ('current-kitchen', 1, 'PLACED', 'ACCEPTED', 5, NULL),
  ('current-kitchen', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 12, NULL),
  ('current-preparing', 1, 'PLACED', 'ACCEPTED', 5, NULL),
  ('current-preparing', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 11, NULL),
  ('current-preparing', 3, 'SENT_TO_KITCHEN', 'PREPARING', 20, NULL),
  ('current-ready', 1, 'PLACED', 'ACCEPTED', 4, NULL),
  ('current-ready', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 10, NULL),
  ('current-ready', 3, 'SENT_TO_KITCHEN', 'PREPARING', 18, NULL),
  ('current-ready', 4, 'PREPARING', 'READY', 36, NULL),
  ('current-delivery', 1, 'PLACED', 'ACCEPTED', 6, NULL),
  ('current-delivery', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 12, NULL),
  ('current-delivery', 3, 'SENT_TO_KITCHEN', 'PREPARING', 22, NULL),
  ('current-delivery', 4, 'PREPARING', 'READY', 40, NULL),
  ('current-delivery', 5, 'READY', 'OUT_FOR_DELIVERY', 48, NULL),
  ('cancelled-early', 1, 'PLACED', 'CANCELLED', 9, 'Customer cancelled before kitchen'),
  ('cancelled-preparing', 1, 'PLACED', 'ACCEPTED', 5, NULL),
  ('cancelled-preparing', 2, 'ACCEPTED', 'SENT_TO_KITCHEN', 11, NULL),
  ('cancelled-preparing', 3, 'SENT_TO_KITCHEN', 'PREPARING', 19, NULL),
  ('cancelled-preparing', 4, 'PREPARING', 'CANCELLED', 27, 'Customer cancelled during preparation');

CREATE TEMP TABLE catalog_order_money ON COMMIT DROP AS
SELECT
  header.order_key,
  md5('luqma-live-customer-order-' || header.order_key)::uuid AS order_id,
  SUM(price.price * line.quantity) AS subtotal,
  CASE WHEN header.order_type = 'DELIVERY' THEN 8.0000 ELSE 0.0000 END AS delivery_fee
FROM catalog_order_header header
JOIN catalog_order_line line ON line.order_key = header.order_key
JOIN menu_item_prices price
  ON price.menu_item_id = line.menu_item_id
 AND price.status = 'ACTIVE'
 AND price.deleted_at IS NULL
GROUP BY header.order_key, header.order_type;

DO $$
DECLARE
  missing INTEGER;
  catalog_miss INTEGER;
BEGIN
  SELECT count(*) INTO missing
  FROM catalog_order_header header
  LEFT JOIN catalog_order_money money ON money.order_key = header.order_key
  WHERE money.order_key IS NULL;
  IF missing > 0 THEN
    RAISE EXCEPTION 'Catalog order money could not be priced for % headers', missing;
  END IF;

  SELECT count(*) INTO catalog_miss
  FROM catalog_order_line line
  LEFT JOIN menu_items item
    ON item.id = line.menu_item_id
   AND item.deleted_at IS NULL
   AND item.status = 'ACTIVE'
  LEFT JOIN brands brand
    ON brand.id = item.brand_id
   AND brand.brand_code = 'LUQMA'
  WHERE item.id IS NULL OR brand.id IS NULL;
  IF catalog_miss > 0 THEN
    RAISE EXCEPTION 'Refusing to insert % lines that are not live Luqma catalog items', catalog_miss;
  END IF;
END $$;

INSERT INTO orders (
  id, ikal_company_id, legal_entity_id, brand_id, outlet_id, kitchen_id,
  customer_id, sales_channel_id, order_type, status,
  subtotal, discount_total, delivery_fee, tax_total, grand_total,
  currency, customer_note, placed_at, created_at, created_by,
  delivery_address_id, delivery_address_label, delivery_city, delivery_district,
  delivery_address_line, delivery_latitude, delivery_longitude
)
SELECT
  money.order_id,
  '00000000-0000-0000-0000-000000000001'::uuid,
  '45f92290-a928-40a2-d543-1fda29ce03d3'::uuid,
  '00000000-0000-0000-0000-000000000104'::uuid,
  '5b690f13-4151-66c3-99ea-efbf8f8e2aa5'::uuid,
  'be746a02-5312-263c-427f-2a55c6952c08'::uuid,
  md5('dev-customer-1')::uuid,
  '00000000-0000-0000-0000-000000000301'::uuid,
  header.order_type,
  header.status,
  money.subtotal,
  0.0000,
  money.delivery_fee,
  ROUND((money.subtotal + money.delivery_fee) * 0.1500, 4),
  money.subtotal + money.delivery_fee
    + ROUND((money.subtotal + money.delivery_fee) * 0.1500, 4),
  'SAR',
  header.note,
  now() - make_interval(hours => header.placed_hours_ago),
  now() - make_interval(hours => header.placed_hours_ago),
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
  CASE WHEN header.order_type = 'DELIVERY'
    THEN md5('dev-customer-address-' || (md5('dev-customer-1')::uuid)::text)::uuid END,
  CASE WHEN header.order_type = 'DELIVERY' THEN address.label END,
  CASE WHEN header.order_type = 'DELIVERY' THEN address.city END,
  CASE WHEN header.order_type = 'DELIVERY' THEN address.district END,
  CASE WHEN header.order_type = 'DELIVERY' THEN address.address_line END,
  CASE WHEN header.order_type = 'DELIVERY' THEN address.latitude END,
  CASE WHEN header.order_type = 'DELIVERY' THEN address.longitude END
FROM catalog_order_header header
JOIN catalog_order_money money ON money.order_key = header.order_key
LEFT JOIN customer_addresses address
  ON address.id = md5('dev-customer-address-' || (md5('dev-customer-1')::uuid)::text)::uuid
ON CONFLICT (id) DO NOTHING;

INSERT INTO order_items (
  id, order_id, menu_item_id, kitchen_id, item_name_snapshot_en, item_name_snapshot_ar,
  quantity, unit_price, total_price, status, created_at, created_by
)
SELECT
  md5('luqma-live-customer-item-' || line.order_key || '-' || line.menu_item_id::text)::uuid,
  money.order_id,
  line.menu_item_id,
  'be746a02-5312-263c-427f-2a55c6952c08'::uuid,
  item.display_name_en,
  item.display_name_ar,
  line.quantity,
  price.price,
  price.price * line.quantity,
  header.item_status,
  now() - make_interval(hours => header.placed_hours_ago),
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid
FROM catalog_order_line line
JOIN catalog_order_header header ON header.order_key = line.order_key
JOIN catalog_order_money money ON money.order_key = line.order_key
JOIN menu_items item ON item.id = line.menu_item_id
JOIN menu_item_prices price
  ON price.menu_item_id = item.id
 AND price.status = 'ACTIVE'
 AND price.deleted_at IS NULL
ON CONFLICT (id) DO NOTHING;

INSERT INTO order_status_history (
  id, order_id, from_status, to_status, changed_by, reason, changed_at, created_at
)
SELECT
  md5('luqma-live-customer-history-' || history.order_key || '-' || history.seq)::uuid,
  money.order_id,
  history.from_status,
  history.to_status,
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid,
  history.reason,
  now() - make_interval(hours => header.placed_hours_ago)
    + make_interval(mins => history.minutes_after_place),
  now() - make_interval(hours => header.placed_hours_ago)
    + make_interval(mins => history.minutes_after_place)
FROM catalog_order_history history
JOIN catalog_order_header header ON header.order_key = history.order_key
JOIN catalog_order_money money ON money.order_key = history.order_key
ON CONFLICT (id) DO NOTHING;

INSERT INTO payments (
  id, ikal_company_id, order_id, method, status, amount, currency,
  provider, provider_payment_id, created_at, created_by
)
SELECT
  md5('luqma-live-customer-payment-' || header.order_key)::uuid,
  '00000000-0000-0000-0000-000000000001'::uuid,
  money.order_id,
  header.payment_method,
  header.payment_status,
  money.subtotal + money.delivery_fee
    + ROUND((money.subtotal + money.delivery_fee) * 0.1500, 4),
  'SAR',
  'ikal-payment-simulator',
  'live-catalog-' || header.order_key,
  now() - make_interval(hours => header.placed_hours_ago),
  '0828642c-b100-409f-8c91-ca36d21e0c9f'::uuid
FROM catalog_order_header header
JOIN catalog_order_money money ON money.order_key = header.order_key
ON CONFLICT (id) DO NOTHING;

COMMIT;

SELECT
  o.order_number,
  o.status,
  o.order_type,
  o.grand_total,
  string_agg(oi.item_name_snapshot_en || ' x' || oi.quantity, ', ' ORDER BY oi.item_name_snapshot_en) AS items
FROM orders o
JOIN order_items oi ON oi.order_id = o.id AND oi.deleted_at IS NULL
WHERE o.customer_id = md5('dev-customer-1')::uuid
  AND o.deleted_at IS NULL
  AND o.id IN (
    SELECT md5('luqma-live-customer-order-' || order_key)::uuid
    FROM (VALUES
      ('completed-1'),('completed-2'),('completed-3'),('completed-4'),('completed-5'),
      ('current-placed'),('current-accepted'),('current-kitchen'),('current-preparing'),
      ('current-ready'),('current-delivery'),('cancelled-early'),('cancelled-preparing')
    ) keys(order_key)
  )
GROUP BY o.order_number, o.status, o.order_type, o.grand_total
ORDER BY o.status, o.order_number;
