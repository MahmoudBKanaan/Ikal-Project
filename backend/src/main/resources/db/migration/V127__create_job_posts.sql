-- SKB v3 sections 8.3, 8.6 and 24.1: bilingual, Arabic-searchable job posts.
CREATE TABLE job_posts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    description_en TEXT NOT NULL,
    description_ar TEXT NOT NULL,
    requirements_en TEXT NOT NULL,
    requirements_ar TEXT NOT NULL,
    normalized_search_text TEXT NOT NULL,
    job_type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    published_at TIMESTAMPTZ,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_job_posts_job_type CHECK
        (job_type IN ('FULL_TIME','PART_TIME','CONTRACT','INTERNSHIP','TEMPORARY')),
    CONSTRAINT ck_job_posts_status CHECK (status IN ('DRAFT','PUBLISHED','CLOSED')),
    CONSTRAINT ck_job_posts_title_en_not_blank CHECK (btrim(title_en) <> ''),
    CONSTRAINT ck_job_posts_title_ar_not_blank CHECK (btrim(title_ar) <> ''),
    CONSTRAINT ck_job_posts_description_en_not_blank CHECK (btrim(description_en) <> ''),
    CONSTRAINT ck_job_posts_description_ar_not_blank CHECK (btrim(description_ar) <> ''),
    CONSTRAINT ck_job_posts_requirements_en_not_blank CHECK (btrim(requirements_en) <> ''),
    CONSTRAINT ck_job_posts_requirements_ar_not_blank CHECK (btrim(requirements_ar) <> ''),
    CONSTRAINT ck_job_posts_normalized_search_not_blank CHECK (btrim(normalized_search_text) <> ''),
    CONSTRAINT ck_job_posts_lifecycle CHECK (
        (status = 'DRAFT' AND published_at IS NULL AND closed_at IS NULL)
        OR (status = 'PUBLISHED' AND published_at IS NOT NULL AND closed_at IS NULL)
        OR (status = 'CLOSED' AND published_at IS NOT NULL AND closed_at IS NOT NULL
            AND closed_at >= published_at)),
    CONSTRAINT ck_job_posts_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_job_posts_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_job_posts_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_job_posts_company_status
    ON job_posts (ikal_company_id, status) WHERE deleted_at IS NULL;
CREATE INDEX ix_job_posts_public
    ON job_posts (published_at DESC, id) WHERE deleted_at IS NULL AND status = 'PUBLISHED';
CREATE INDEX ix_job_posts_normalized_search_text
    ON job_posts (normalized_search_text) WHERE deleted_at IS NULL;
