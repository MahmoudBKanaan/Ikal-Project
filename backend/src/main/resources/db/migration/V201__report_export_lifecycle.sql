-- KB section 61.40: persistent, tenant-owned report and audit export lifecycle.
CREATE TABLE report_exports (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    report_code VARCHAR(80) NOT NULL,
    required_permission VARCHAR(100) NOT NULL,
    status VARCHAR(30) NOT NULL,
    file_asset_id UUID NOT NULL REFERENCES file_assets(id),
    row_count BIGINT NOT NULL,
    requested_by UUID NOT NULL REFERENCES app_users(id),
    idempotency_key VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_report_export_command UNIQUE (ikal_company_id, idempotency_key),
    CONSTRAINT ck_report_export_status CHECK (status IN ('READY', 'FAILED')),
    CONSTRAINT ck_report_export_rows CHECK (row_count >= 0),
    CONSTRAINT ck_report_export_code CHECK (btrim(report_code) <> ''),
    CONSTRAINT ck_report_export_key CHECK (btrim(idempotency_key) <> '')
);

CREATE INDEX ix_report_exports_owner_created
    ON report_exports (ikal_company_id, created_at DESC);

INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES
    ('analytics.export', 'analytics', 'report', 'export',
     'Export bounded reports', 'تصدير التقارير المحدودة'),
    ('audit.export', 'audit', 'event', 'export',
     'Export bounded audit events', 'تصدير أحداث التدقيق المحدودة')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT existing.role_id, export_permission.id
FROM role_permissions existing
JOIN permissions read_permission ON read_permission.id = existing.permission_id
JOIN permissions export_permission ON export_permission.code =
    CASE read_permission.code
        WHEN 'analytics.read' THEN 'analytics.export'
        WHEN 'audit.read' THEN 'audit.export'
    END
WHERE read_permission.code IN ('analytics.read', 'audit.read')
ON CONFLICT (role_id, permission_id) DO NOTHING;
