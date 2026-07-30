-- SKB v3 sections 25.2 and 27: HR metadata links to private, scan-gated file assets.
CREATE TABLE employee_documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    type VARCHAR(40) NOT NULL,
    file_id UUID NOT NULL REFERENCES file_assets(id),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    expires_at DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_employee_documents_type CHECK (type IN
        ('NATIONAL_ID','IQAMA','PASSPORT','EMPLOYMENT_CONTRACT',
         'MEDICAL_CERTIFICATE','QUALIFICATION','OTHER')),
    CONSTRAINT ck_employee_documents_status CHECK
        (status IN ('ACTIVE','EXPIRED','REVOKED')),
    CONSTRAINT ck_employee_documents_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_employee_documents_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_employee_documents_version_non_negative CHECK (version >= 0)
);

CREATE UNIQUE INDEX uq_employee_documents_active_file
    ON employee_documents (ikal_company_id, file_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_employee_documents_employee
    ON employee_documents (ikal_company_id, employee_id, created_at DESC)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_employee_documents_expiry
    ON employee_documents (expires_at) WHERE deleted_at IS NULL AND status = 'ACTIVE';
