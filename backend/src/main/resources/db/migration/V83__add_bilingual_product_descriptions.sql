-- SKB v3 section 8.3: product descriptions use explicit English and Arabic columns.
ALTER TABLE products
    ADD COLUMN description_en TEXT,
    ADD COLUMN description_ar TEXT,
    ADD CONSTRAINT ck_products_description_language_pair CHECK (
        (description_en IS NULL AND description_ar IS NULL)
        OR
        (description_en IS NOT NULL
            AND btrim(description_en) <> ''
            AND description_ar IS NOT NULL
            AND btrim(description_ar) <> ''));
