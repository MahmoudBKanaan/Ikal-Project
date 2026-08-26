ALTER TABLE purchase_orders
    ALTER COLUMN currency TYPE VARCHAR(3) USING trim(currency);
