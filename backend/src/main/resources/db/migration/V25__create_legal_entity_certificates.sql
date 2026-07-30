CREATE TABLE legal_entity_certificates (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    type VARCHAR(80) NOT NULL,
    file_secret_ref VARCHAR(512) NOT NULL,
    issued_at DATE NOT NULL,
    expires_at DATE NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_legal_entity_certificates_type_not_blank CHECK (btrim(type) <> ''),
    CONSTRAINT ck_legal_entity_certificates_file_secret_ref_not_blank CHECK (btrim(file_secret_ref) <> ''),
    CONSTRAINT ck_legal_entity_certificates_status_not_blank CHECK (btrim(status) <> ''),
    CONSTRAINT ck_legal_entity_certificates_valid_date_range CHECK (expires_at >= issued_at),
    CONSTRAINT ck_legal_entity_certificates_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_legal_entity_certificates_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_legal_entity_certificates_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_legal_entity_certificates_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_legal_entity_certificates_legal_entity_id ON legal_entity_certificates (legal_entity_id);
CREATE INDEX ix_legal_entity_certificates_type ON legal_entity_certificates (type);
CREATE INDEX ix_legal_entity_certificates_status ON legal_entity_certificates (status);
CREATE INDEX ix_legal_entity_certificates_expires_at ON legal_entity_certificates (expires_at);
CREATE INDEX ix_legal_entity_certificates_deleted_at ON legal_entity_certificates (deleted_at);
