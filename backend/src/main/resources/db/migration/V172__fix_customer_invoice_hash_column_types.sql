-- SHA-256 values have a fixed encoded length, but VARCHAR is intentional:
-- PostgreSQL CHAR pads values and does not match the JPA String mapping.
ALTER TABLE customer_invoices
    ALTER COLUMN xml_sha256 TYPE VARCHAR(64),
    ALTER COLUMN pdf_sha256 TYPE VARCHAR(64);
