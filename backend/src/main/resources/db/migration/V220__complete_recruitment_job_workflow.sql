-- IFM-27: scoped, dated and versioned recruitment job publication workflow.
ALTER TABLE job_posts
    ADD COLUMN brand_id UUID REFERENCES brands(id),
    ADD COLUMN department_id UUID REFERENCES departments(id),
    ADD COLUMN outlet_id UUID REFERENCES outlets(id),
    ADD COLUMN applications_open_at TIMESTAMPTZ,
    ADD COLUMN applications_close_at TIMESTAMPTZ,
    ADD COLUMN archived_at TIMESTAMPTZ;

UPDATE job_posts
SET applications_open_at = COALESCE(published_at, created_at),
    applications_close_at = COALESCE(closed_at, TIMESTAMPTZ '9999-12-31 23:59:59+00')
WHERE applications_open_at IS NULL OR applications_close_at IS NULL;

ALTER TABLE job_posts
    ALTER COLUMN applications_open_at SET NOT NULL,
    ALTER COLUMN applications_close_at SET NOT NULL,
    DROP CONSTRAINT ck_job_posts_status,
    DROP CONSTRAINT ck_job_posts_lifecycle,
    ADD CONSTRAINT ck_job_posts_status
        CHECK (status IN ('DRAFT','PUBLISHED','CLOSED','ARCHIVED')),
    ADD CONSTRAINT ck_job_posts_application_dates
        CHECK (applications_close_at > applications_open_at),
    ADD CONSTRAINT ck_job_posts_lifecycle CHECK (
        (status = 'DRAFT' AND published_at IS NULL AND closed_at IS NULL AND archived_at IS NULL)
        OR (status = 'PUBLISHED' AND published_at IS NOT NULL AND closed_at IS NULL AND archived_at IS NULL)
        OR (status = 'CLOSED' AND published_at IS NOT NULL AND closed_at IS NOT NULL
            AND archived_at IS NULL AND closed_at >= published_at)
        OR (status = 'ARCHIVED' AND archived_at IS NOT NULL
            AND (published_at IS NULL OR closed_at IS NOT NULL))
    );

CREATE INDEX ix_job_posts_scope
    ON job_posts (ikal_company_id, brand_id, department_id, outlet_id, status)
    WHERE deleted_at IS NULL;

DROP INDEX IF EXISTS ix_job_posts_public;
CREATE INDEX ix_job_posts_public
    ON job_posts (published_at DESC, applications_open_at, applications_close_at, id)
    WHERE deleted_at IS NULL AND status = 'PUBLISHED';
