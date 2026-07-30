-- SKB v3: certificates contain only opaque external secret-store references, never file bytes,
-- local paths, public URLs, private keys, or plaintext certificate material.
ALTER TABLE legal_entity_certificates
    ADD CONSTRAINT ck_legal_entity_certificates_file_secret_ref_format
    CHECK (file_secret_ref ~ '^secret://[^[:space:]]+$');
