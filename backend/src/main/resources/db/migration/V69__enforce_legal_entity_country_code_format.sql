ALTER TABLE legal_entities
    ADD CONSTRAINT ck_legal_entities_country_code_format
        CHECK (country_code ~ '^[A-Z]{2}$');

COMMENT ON CONSTRAINT ck_legal_entities_country_code_format ON legal_entities IS
    'LegalEntity.countryCode must be an uppercase two-letter ISO-style code';
