ALTER TABLE legal_entities
    ALTER COLUMN commercial_registration_number DROP NOT NULL,
    DROP CONSTRAINT ck_legal_entities_commercial_registration_number_not_blank,
    ADD CONSTRAINT ck_legal_entities_commercial_registration_number_optional_nonblank
        CHECK (commercial_registration_number IS NULL
            OR btrim(commercial_registration_number) <> '');

COMMENT ON COLUMN legal_entities.commercial_registration_number IS
    'Optional commercial registration number per SKB v3 section 18.2';
