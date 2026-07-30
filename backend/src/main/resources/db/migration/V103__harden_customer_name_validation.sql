-- SKB v3 sections 8.7 and 22.1: names support Unicode/Arabic but never control characters.
ALTER TABLE customers
    ADD CONSTRAINT ck_customers_full_name_no_control_chars
        CHECK (full_name !~ '[[:cntrl:]]');
