-- SKB v3 section 25.3: basic employee HR requests with server-owned review state.
CREATE TABLE hr_requests (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    type VARCHAR(40) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    reviewed_by UUID REFERENCES app_users(id),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_hr_requests_type CHECK (type IN
        ('ANNUAL_LEAVE','SICK_LEAVE','UNPAID_LEAVE','EMPLOYMENT_LETTER',
         'SALARY_CERTIFICATE','DOCUMENT_REQUEST','OTHER')),
    CONSTRAINT ck_hr_requests_status CHECK
        (status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
    CONSTRAINT ck_hr_requests_title_not_blank CHECK (btrim(title) <> ''),
    CONSTRAINT ck_hr_requests_description_not_blank CHECK (btrim(description) <> ''),
    CONSTRAINT ck_hr_requests_review CHECK (
        (status IN ('PENDING','CANCELLED') AND reviewed_by IS NULL AND reviewed_at IS NULL)
        OR (status IN ('APPROVED','REJECTED') AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)),
    CONSTRAINT ck_hr_requests_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_hr_requests_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_hr_requests_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_hr_requests_company_status
    ON hr_requests (ikal_company_id, status, created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_hr_requests_employee
    ON hr_requests (ikal_company_id, employee_id, created_at DESC) WHERE deleted_at IS NULL;
