-- SKB v3 section 26.2: bilingual multi-channel notification templates.
CREATE TABLE notification_templates (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(100) NOT NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    body_en TEXT NOT NULL,
    body_ar TEXT NOT NULL,
    channel VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_notification_templates_code UNIQUE (code),
    CONSTRAINT ck_notification_templates_code_valid CHECK (
        code ~ '^[A-Z][A-Z0-9_]{0,99}$'),
    CONSTRAINT ck_notification_templates_channel_valid CHECK (channel IN (
        'IN_APP', 'EMAIL', 'SMS', 'WHATSAPP', 'PUSH')),
    CONSTRAINT ck_notification_templates_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_notification_templates_title_en_not_blank CHECK (btrim(title_en) <> ''),
    CONSTRAINT ck_notification_templates_title_ar_not_blank CHECK (btrim(title_ar) <> ''),
    CONSTRAINT ck_notification_templates_body_en_not_blank CHECK (btrim(body_en) <> ''),
    CONSTRAINT ck_notification_templates_body_ar_not_blank CHECK (btrim(body_ar) <> ''),
    CONSTRAINT ck_notification_templates_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_notification_templates_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_notification_templates_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_notification_templates_channel_status_code
    ON notification_templates (channel, status, code) WHERE deleted_at IS NULL;
