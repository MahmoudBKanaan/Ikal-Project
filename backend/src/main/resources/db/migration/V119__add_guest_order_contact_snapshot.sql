ALTER TABLE orders
    ADD COLUMN guest_full_name VARCHAR(255),
    ADD COLUMN guest_phone VARCHAR(50),
    ADD COLUMN guest_email VARCHAR(255);

ALTER TABLE orders
    ADD CONSTRAINT ck_orders_account_guest_contact_exclusive
    CHECK (customer_id IS NULL
        OR (guest_full_name IS NULL AND guest_phone IS NULL AND guest_email IS NULL)),
    ADD CONSTRAINT ck_orders_guest_contact_pair
    CHECK ((guest_full_name IS NULL AND guest_phone IS NULL)
        OR (guest_full_name IS NOT NULL AND guest_phone IS NOT NULL));
