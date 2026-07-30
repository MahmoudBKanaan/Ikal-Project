-- SKB v3 section 24.2: tenant-scoped applicant PII and application lifecycle.
CREATE TABLE job_applications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    job_post_id UUID NOT NULL REFERENCES job_posts(id),
    applicant_name VARCHAR(255) NOT NULL,
    applicant_email VARCHAR(255) NOT NULL,
    applicant_phone VARCHAR(50) NOT NULL,
    cv_file_id UUID REFERENCES file_assets(id),
    cover_letter TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_job_applications_status CHECK (status IN (
        'SUBMITTED','UNDER_REVIEW','SHORTLISTED','INTERVIEW',
        'ACCEPTED','REJECTED','WITHDRAWN')),
    CONSTRAINT ck_job_applications_name_not_blank CHECK (btrim(applicant_name) <> ''),
    CONSTRAINT ck_job_applications_email_not_blank CHECK (btrim(applicant_email) <> ''),
    CONSTRAINT ck_job_applications_phone_not_blank CHECK (btrim(applicant_phone) <> ''),
    CONSTRAINT ck_job_applications_phone_format CHECK
        (applicant_phone ~ '^[+0-9٠-٩۰-۹() .-]+$'),
    CONSTRAINT ck_job_applications_cover_letter_not_blank CHECK
        (cover_letter IS NULL OR btrim(cover_letter) <> ''),
    CONSTRAINT ck_job_applications_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_job_applications_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_job_applications_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_job_applications_company_status_submitted
    ON job_applications (ikal_company_id, status, submitted_at DESC)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_job_applications_job_post_submitted
    ON job_applications (job_post_id, submitted_at DESC)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_job_applications_email
    ON job_applications (lower(applicant_email)) WHERE deleted_at IS NULL;
