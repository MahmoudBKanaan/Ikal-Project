-- Dedicated rating moderation/reporting contracts (KB CustomerRating + RatingReport).

INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES ('rating.moderate', 'rating', 'rating', 'moderate',
        'Moderate verified customer ratings', 'إدارة تقييمات العملاء الموثقة')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain, resource = EXCLUDED.resource, action = EXCLUDED.action,
    description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar;

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'rating.moderate'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code IN ('ceo', 'dev_super_admin', 'operations_manager', 'system_admin')
ON CONFLICT (role_id, permission_id) DO NOTHING;

CREATE TABLE rating_reports (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    rating_id UUID NOT NULL REFERENCES customer_ratings(id),
    reporter_customer_id UUID NOT NULL REFERENCES customers(id),
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_rating_report_status CHECK (status IN ('OPEN','REVIEWED','DISMISSED')),
    CONSTRAINT ck_rating_report_reason CHECK (btrim(reason) <> ''),
    CONSTRAINT ck_rating_report_review_pair CHECK ((reviewed_by IS NULL) = (reviewed_at IS NULL)),
    CONSTRAINT ck_rating_report_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_rating_report_version CHECK (version >= 0)
);
CREATE UNIQUE INDEX uq_rating_report_reporter ON rating_reports (rating_id, reporter_customer_id)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_rating_report_queue ON rating_reports (status, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE TABLE rating_moderation_history (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    rating_id UUID NOT NULL REFERENCES customer_ratings(id),
    from_status VARCHAR(50) NOT NULL,
    to_status VARCHAR(50) NOT NULL,
    action VARCHAR(20) NOT NULL,
    reason VARCHAR(1000),
    actor_user_id UUID NOT NULL,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_rating_history_action CHECK (action IN ('PUBLISH','HIDE','REJECT'))
);
CREATE INDEX ix_rating_moderation_history ON rating_moderation_history (rating_id, changed_at, id);

CREATE TABLE rating_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(80) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_rating_command_key UNIQUE (ikal_company_id, idempotency_key)
);

CREATE INDEX ix_customer_ratings_moderation ON customer_ratings (status, created_at DESC)
    WHERE deleted_at IS NULL;
