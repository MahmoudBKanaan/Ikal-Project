-- Stable, customer-facing order references. UUID remains the internal identifier.
CREATE SEQUENCE order_public_number_seq START WITH 100001;

ALTER TABLE orders ADD COLUMN order_number VARCHAR(24);

-- Some legacy development rows predate the delivery snapshot fields. The
-- existing constraint is intentionally NOT VALID, but PostgreSQL still checks
-- it whenever those rows are updated. Temporarily remove and restore the same
-- constraint so adding an unrelated public order number does not rewrite or
-- reject legacy address data.
ALTER TABLE orders DROP CONSTRAINT ck_orders_delivery_address_snapshot;

UPDATE orders
SET order_number = 'LQ-' || LPAD(nextval('order_public_number_seq')::text, 6, '0')
WHERE order_number IS NULL;

ALTER TABLE orders
    ADD CONSTRAINT ck_orders_delivery_address_snapshot CHECK (
        (
            order_type = 'DELIVERY'
            AND customer_id IS NOT NULL
            AND delivery_address_id IS NOT NULL
            AND btrim(delivery_address_label) <> ''
            AND btrim(delivery_city) <> ''
            AND btrim(delivery_district) <> ''
            AND btrim(delivery_address_line) <> ''
        )
        OR
        (
            (order_type <> 'DELIVERY' OR customer_id IS NULL)
            AND delivery_address_id IS NULL
            AND delivery_address_label IS NULL
            AND delivery_city IS NULL
            AND delivery_district IS NULL
            AND delivery_address_line IS NULL
            AND delivery_latitude IS NULL
            AND delivery_longitude IS NULL
        )
    ) NOT VALID;

ALTER TABLE orders
    ALTER COLUMN order_number SET DEFAULT
        ('LQ-' || LPAD(nextval('order_public_number_seq')::text, 6, '0')),
    ALTER COLUMN order_number SET NOT NULL;

ALTER TABLE orders
    ADD CONSTRAINT uq_orders_order_number UNIQUE (order_number),
    ADD CONSTRAINT ck_orders_order_number
        CHECK (order_number ~ '^LQ-[0-9]{6,20}$');
