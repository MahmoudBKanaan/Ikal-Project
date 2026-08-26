-- KB §29 PrivacyRequest and §20 customer.privacy.manage.
CREATE TABLE customer_privacy_requests (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    request_type VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    outcome VARCHAR(40),
    notes VARCHAR(2000),
    resolution_notes VARCHAR(2000),
    submitted_at TIMESTAMPTZ NOT NULL,
    resolved_at TIMESTAMPTZ,
    resolved_by UUID REFERENCES app_users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NOT NULL REFERENCES app_users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_customer_privacy_request_type_valid CHECK (
        request_type IN ('EXPORT', 'DELETION', 'ANONYMIZATION')),
    CONSTRAINT ck_customer_privacy_request_status_valid CHECK (
        status IN ('SUBMITTED', 'IN_REVIEW', 'RESOLVED', 'REJECTED')),
    CONSTRAINT ck_customer_privacy_request_outcome_valid CHECK (
        outcome IS NULL OR outcome IN ('COMPLETED', 'REJECTED')),
    CONSTRAINT ck_customer_privacy_request_open_has_no_outcome CHECK (
        (status IN ('SUBMITTED', 'IN_REVIEW') AND outcome IS NULL AND resolved_at IS NULL
            AND resolved_by IS NULL)
        OR (status IN ('RESOLVED', 'REJECTED') AND outcome IS NOT NULL AND resolved_at IS NOT NULL
            AND resolved_by IS NOT NULL)),
    CONSTRAINT ck_customer_privacy_request_outcome_matches_status CHECK (
        outcome IS NULL
        OR (outcome = 'COMPLETED' AND status = 'RESOLVED')
        OR (outcome = 'REJECTED' AND status = 'REJECTED')),
    CONSTRAINT ck_customer_privacy_request_notes_no_control_chars CHECK (
        notes IS NULL OR notes !~ '[[:cntrl:]]'),
    CONSTRAINT ck_customer_privacy_request_resolution_notes_no_control_chars CHECK (
        resolution_notes IS NULL OR resolution_notes !~ '[[:cntrl:]]'),
    CONSTRAINT ck_customer_privacy_request_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_privacy_request_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_customer_privacy_request_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_customer_privacy_requests_customer_submitted
    ON customer_privacy_requests (customer_id, submitted_at DESC)
    WHERE deleted_at IS NULL;

INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES (
    'customer.privacy.manage',
    'customer',
    'privacy',
    'manage',
    'Handle export/deletion/anonymization requests',
    'معالجة طلبات التصدير أو الحذف أو إخفاء الهوية'
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'customer.privacy.manage'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code IN ('ceo', 'dev_super_admin')
ON CONFLICT (role_id, permission_id) DO NOTHING;
