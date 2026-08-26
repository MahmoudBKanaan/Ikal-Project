-- Replace recruitment management-document shims with dedicated KB aggregates.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES
    ('recruitment.job.manage', 'recruitment', 'job', 'manage', 'Manage recruitment job posts and questions', 'إدارة إعلانات وأسئلة التوظيف'),
    ('recruitment.application.manage', 'recruitment', 'application', 'manage', 'Manage applications, interviews and communications', 'إدارة الطلبات والمقابلات والمراسلات'),
    ('recruitment.application.sensitive.read', 'recruitment', 'application', 'sensitive_read', 'Read applicant PII and CV metadata', 'قراءة بيانات المتقدم الحساسة وبيانات السيرة الذاتية')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain, resource = EXCLUDED.resource, action = EXCLUDED.action,
    description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar;

INSERT INTO role_permissions (role_id, permission_id)
SELECT DISTINCT rp.role_id, canonical.id
FROM role_permissions rp
JOIN permissions legacy ON legacy.id = rp.permission_id AND legacy.code = 'recruitment.manage'
CROSS JOIN permissions canonical
WHERE canonical.code IN ('recruitment.job.manage', 'recruitment.application.manage',
                          'recruitment.application.sensitive.read')
ON CONFLICT (role_id, permission_id) DO NOTHING;

CREATE TABLE job_questions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    job_post_id UUID NOT NULL REFERENCES job_posts(id),
    prompt_en VARCHAR(1000) NOT NULL,
    prompt_ar VARCHAR(1000) NOT NULL,
    response_type VARCHAR(30) NOT NULL,
    required BOOLEAN NOT NULL DEFAULT false,
    options_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    sort_order INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_job_question_response_type CHECK (response_type IN
        ('SHORT_TEXT','LONG_TEXT','SINGLE_CHOICE','MULTIPLE_CHOICE','BOOLEAN')),
    CONSTRAINT ck_job_question_prompts CHECK (btrim(prompt_en) <> '' AND btrim(prompt_ar) <> ''),
    CONSTRAINT ck_job_question_sort_order CHECK (sort_order >= 0),
    CONSTRAINT ck_job_question_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_job_questions_job_order ON job_questions (job_post_id, sort_order)
    WHERE deleted_at IS NULL;

CREATE TABLE recruitment_interviews (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    application_id UUID NOT NULL REFERENCES job_applications(id),
    scheduled_at TIMESTAMPTZ NOT NULL,
    location VARCHAR(500), meeting_url VARCHAR(1000),
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED', notes VARCHAR(4000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_recruitment_interview_status CHECK (status IN
        ('SCHEDULED','COMPLETED','CANCELLED','NO_SHOW')),
    CONSTRAINT ck_recruitment_interview_destination CHECK
        (location IS NOT NULL OR meeting_url IS NOT NULL),
    CONSTRAINT ck_recruitment_interview_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_recruitment_interviews_application_time
    ON recruitment_interviews (application_id, scheduled_at) WHERE deleted_at IS NULL;

CREATE TABLE applicant_communications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    application_id UUID NOT NULL REFERENCES job_applications(id),
    channel VARCHAR(20) NOT NULL,
    subject_en VARCHAR(255) NOT NULL, subject_ar VARCHAR(255) NOT NULL,
    body_en VARCHAR(4000) NOT NULL, body_ar VARCHAR(4000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED', queued_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_applicant_communication_channel CHECK (channel IN ('EMAIL','SMS','WHATSAPP')),
    CONSTRAINT ck_applicant_communication_status CHECK (status IN ('QUEUED','SENT','FAILED')),
    CONSTRAINT ck_applicant_communication_content CHECK
        (btrim(subject_en) <> '' AND btrim(subject_ar) <> '' AND btrim(body_en) <> '' AND btrim(body_ar) <> ''),
    CONSTRAINT ck_applicant_communication_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_applicant_communications_application_time
    ON applicant_communications (application_id, queued_at DESC) WHERE deleted_at IS NULL;

CREATE TABLE recruitment_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(80) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_recruitment_command_key UNIQUE (ikal_company_id, idempotency_key)
);
