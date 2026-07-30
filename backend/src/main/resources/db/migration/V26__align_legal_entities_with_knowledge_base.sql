UPDATE legal_entities
SET legal_name_ar = legal_name_en
WHERE legal_name_ar IS NULL
   OR btrim(legal_name_ar) = '';

ALTER TABLE legal_entities
    ALTER COLUMN legal_name_ar SET NOT NULL,
    ADD CONSTRAINT ck_legal_entities_legal_name_ar_not_blank CHECK (btrim(legal_name_ar) <> ''),
    ADD CONSTRAINT uq_legal_entities_commercial_registration_number UNIQUE (commercial_registration_number);
