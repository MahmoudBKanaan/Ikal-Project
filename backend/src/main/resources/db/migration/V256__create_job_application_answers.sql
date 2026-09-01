-- Preserve answers against the exact published recruitment question schema at submission time.
CREATE TABLE job_application_answers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    job_application_id UUID NOT NULL REFERENCES job_applications(id),
    job_question_id UUID NOT NULL REFERENCES job_questions(id),
    prompt_en_snapshot VARCHAR(1000) NOT NULL,
    prompt_ar_snapshot VARCHAR(1000) NOT NULL,
    response_type_snapshot VARCHAR(30) NOT NULL,
    answer_values_json JSONB NOT NULL,
    sort_order INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_job_application_answers_question
        UNIQUE (ikal_company_id, job_application_id, job_question_id),
    CONSTRAINT ck_job_application_answers_response_type CHECK (response_type_snapshot IN (
        'SHORT_TEXT','LONG_TEXT','SINGLE_CHOICE','MULTIPLE_CHOICE','BOOLEAN')),
    CONSTRAINT ck_job_application_answers_values_array CHECK (
        jsonb_typeof(answer_values_json) = 'array' AND jsonb_array_length(answer_values_json) > 0),
    CONSTRAINT ck_job_application_answers_sort_order CHECK (sort_order >= 0),
    CONSTRAINT ck_job_application_answers_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_job_application_answers_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_job_application_answers_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_job_application_answers_application
    ON job_application_answers (ikal_company_id, job_application_id, sort_order)
    WHERE deleted_at IS NULL;
