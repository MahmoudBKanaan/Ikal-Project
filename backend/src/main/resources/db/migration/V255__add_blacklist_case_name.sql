ALTER TABLE customer_blacklist_records
    ADD COLUMN case_name VARCHAR(160);

UPDATE customer_blacklist_records
SET case_name = LEFT(reason, 160)
WHERE case_name IS NULL;

ALTER TABLE customer_blacklist_records
    ALTER COLUMN case_name SET NOT NULL;

ALTER TABLE customer_blacklist_records
    ADD CONSTRAINT ck_customer_blacklist_case_name_nonblank
        CHECK (BTRIM(case_name) <> '');
