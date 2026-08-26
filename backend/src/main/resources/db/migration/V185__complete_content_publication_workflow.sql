-- Complete the KB content publication workflow and its dedicated authority boundaries.
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES
    ('content.preview', 'content', 'content', 'preview', 'Preview protected content drafts', 'معاينة مسودات المحتوى المحمية'),
    ('content.publish', 'content', 'content', 'publish', 'Publish and unpublish public content', 'نشر وإلغاء نشر المحتوى العام'),
    ('legal.publish', 'legal', 'document', 'publish', 'Publish versioned legal documents', 'نشر إصدارات المستندات القانونية')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain, resource = EXCLUDED.resource, action = EXCLUDED.action,
    description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar;

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code IN ('content.preview','content.publish','legal.publish')
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code IN ('ceo','dev_super_admin','content_manager','system_admin')
ON CONFLICT (role_id, permission_id) DO NOTHING;

ALTER TABLE contact_messages
    ADD COLUMN resolved_by UUID,
    ADD COLUMN resolved_at TIMESTAMPTZ,
    ADD COLUMN resolution_note VARCHAR(1000);

UPDATE contact_messages
SET resolved_by = COALESCE(updated_by, created_by),
    resolved_at = updated_at,
    resolution_note = 'Migrated resolved contact message'
WHERE status = 'RESOLVED';

-- Some historical imports have no actor metadata. Preserve a non-user sentinel only for those
-- migrated rows; all new resolutions are written with the authenticated actor.
UPDATE contact_messages
SET resolved_by = '00000000-0000-0000-0000-000000000000'
WHERE status = 'RESOLVED' AND resolved_by IS NULL;

ALTER TABLE contact_messages
    ADD CONSTRAINT ck_contact_message_resolution CHECK (
        (status = 'RESOLVED' AND resolved_by IS NOT NULL AND resolved_at IS NOT NULL AND resolution_note IS NOT NULL)
        OR (status <> 'RESOLVED' AND resolved_by IS NULL AND resolved_at IS NULL AND resolution_note IS NULL));

CREATE TABLE content_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(80) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_content_command_key UNIQUE (ikal_company_id, idempotency_key)
);
