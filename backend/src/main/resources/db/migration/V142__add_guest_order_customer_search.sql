-- SKB v3 section 8.6: Arabic order search by guest customer name or phone.
ALTER TABLE orders
    ADD COLUMN normalized_guest_name_search_text TEXT
        GENERATED ALWAYS AS (ikal_normalize_arabic_search(guest_full_name)) STORED,
    ADD COLUMN normalized_guest_phone_search_text TEXT
        GENERATED ALWAYS AS (ikal_normalize_customer_phone(guest_phone)) STORED;

CREATE INDEX ix_orders_normalized_guest_name_search_text
    ON orders (normalized_guest_name_search_text)
    WHERE deleted_at IS NULL AND guest_full_name IS NOT NULL;

CREATE INDEX ix_orders_normalized_guest_phone_search_text
    ON orders (normalized_guest_phone_search_text)
    WHERE deleted_at IS NULL AND guest_phone IS NOT NULL;
