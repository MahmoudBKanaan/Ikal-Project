-- SKB v3 sections 8.6 and 22.1: preserve display phone and derive a canonical search key.
CREATE OR REPLACE FUNCTION ikal_normalize_customer_phone(input TEXT)
RETURNS TEXT
LANGUAGE plpgsql
IMMUTABLE
STRICT
AS $$
DECLARE
    digits TEXT;
BEGIN
    digits := translate(
        input,
        E'\u0660\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669\u06F0\u06F1\u06F2\u06F3\u06F4\u06F5\u06F6\u06F7\u06F8\u06F9',
        '01234567890123456789'
    );
    digits := regexp_replace(digits, '[^0-9]', '', 'g');

    IF digits LIKE '00%' THEN
        digits := substring(digits FROM 3);
    END IF;
    IF length(digits) = 10 AND digits LIKE '05%' THEN
        RETURN '966' || substring(digits FROM 2);
    END IF;
    IF length(digits) = 9 AND digits LIKE '5%' THEN
        RETURN '966' || digits;
    END IF;
    IF length(digits) >= 13 AND digits LIKE '9660%' THEN
        RETURN '966' || substring(digits FROM 5);
    END IF;
    RETURN digits;
END;
$$;

ALTER TABLE customers
    ADD COLUMN normalized_phone_search_text TEXT
        GENERATED ALWAYS AS (ikal_normalize_customer_phone(phone)) STORED;

CREATE INDEX ix_customers_normalized_phone_search_text
    ON customers (normalized_phone_search_text)
    WHERE deleted_at IS NULL;

COMMENT ON COLUMN customers.normalized_phone_search_text IS
    'Canonical digits-only Saudi phone key for search; phone remains the display value.';
