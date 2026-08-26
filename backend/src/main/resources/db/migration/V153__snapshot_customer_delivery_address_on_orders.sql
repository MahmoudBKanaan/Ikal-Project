ALTER TABLE orders
    ADD COLUMN delivery_address_id UUID REFERENCES customer_addresses(id),
    ADD COLUMN delivery_address_label VARCHAR(100),
    ADD COLUMN delivery_city VARCHAR(120),
    ADD COLUMN delivery_district VARCHAR(120),
    ADD COLUMN delivery_address_line VARCHAR(500),
    ADD COLUMN delivery_latitude NUMERIC(9, 6),
    ADD COLUMN delivery_longitude NUMERIC(9, 6),
    ADD CONSTRAINT ck_orders_delivery_address_snapshot CHECK (
        (order_type = 'DELIVERY'
            AND customer_id IS NOT NULL
            AND delivery_address_id IS NOT NULL
            AND btrim(delivery_address_label) <> ''
            AND btrim(delivery_city) <> ''
            AND btrim(delivery_district) <> ''
            AND btrim(delivery_address_line) <> '')
        OR
        ((order_type <> 'DELIVERY' OR customer_id IS NULL)
            AND delivery_address_id IS NULL
            AND delivery_address_label IS NULL
            AND delivery_city IS NULL
            AND delivery_district IS NULL
            AND delivery_address_line IS NULL
            AND delivery_latitude IS NULL
            AND delivery_longitude IS NULL)) NOT VALID,
    ADD CONSTRAINT ck_orders_delivery_latitude_range CHECK (
        delivery_latitude IS NULL OR delivery_latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_orders_delivery_longitude_range CHECK (
        delivery_longitude IS NULL OR delivery_longitude BETWEEN -180 AND 180);

CREATE INDEX ix_orders_delivery_address_id
    ON orders (delivery_address_id) WHERE delivery_address_id IS NOT NULL;
