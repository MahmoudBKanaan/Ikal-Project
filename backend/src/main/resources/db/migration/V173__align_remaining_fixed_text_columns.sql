-- Align PostgreSQL text types with their JPA String mappings. Length is still
-- enforced without CHAR's space-padding semantics.
ALTER TABLE customer_invoices
    ALTER COLUMN supplier_country_code TYPE VARCHAR(2);

ALTER TABLE file_assets
    ALTER COLUMN sha256 TYPE VARCHAR(64);

ALTER TABLE zatca_submissions
    ALTER COLUMN payload_sha256 TYPE VARCHAR(64);
