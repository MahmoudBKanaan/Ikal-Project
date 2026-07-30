-- SKB v3 section 23.5: versioned bilingual legal documents.
CREATE TABLE legal_documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    type VARCHAR(50) NOT NULL,
    document_version VARCHAR(64) NOT NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    body_en TEXT NOT NULL,
    body_ar TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_legal_documents_type_document_version UNIQUE (type, document_version),
    CONSTRAINT ck_legal_documents_document_version_not_blank CHECK (btrim(document_version) <> ''),
    CONSTRAINT ck_legal_documents_document_version_format
        CHECK (document_version ~ '^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$'),
    CONSTRAINT ck_legal_documents_title_en_not_blank CHECK (btrim(title_en) <> ''),
    CONSTRAINT ck_legal_documents_title_ar_not_blank CHECK (btrim(title_ar) <> ''),
    CONSTRAINT ck_legal_documents_body_en_not_blank CHECK (btrim(body_en) <> ''),
    CONSTRAINT ck_legal_documents_body_ar_not_blank CHECK (btrim(body_ar) <> ''),
    CONSTRAINT ck_legal_documents_type_valid CHECK (type IN (
        'PRIVACY_POLICY', 'TERMS_AND_CONDITIONS', 'COOKIE_POLICY',
        'APPLICANT_PRIVACY_NOTICE', 'CUSTOMER_PRIVACY_NOTICE',
        'EMPLOYEE_PRIVACY_NOTICE', 'REFUND_POLICY', 'DELIVERY_POLICY'
    )),
    CONSTRAINT ck_legal_documents_status_valid CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_legal_documents_published_at_required
        CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL),
    CONSTRAINT ck_legal_documents_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_legal_documents_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_legal_documents_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_legal_documents_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_legal_documents_type_status_published_at
    ON legal_documents (type, status, published_at DESC);
CREATE INDEX ix_legal_documents_deleted_at ON legal_documents (deleted_at);

CREATE FUNCTION prevent_legal_document_identity_change()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.type IS DISTINCT FROM OLD.type
            OR NEW.document_version IS DISTINCT FROM OLD.document_version THEN
        RAISE EXCEPTION 'legal document type and document version are immutable';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_legal_documents_immutable_version
BEFORE UPDATE ON legal_documents
FOR EACH ROW
EXECUTE FUNCTION prevent_legal_document_identity_change();
