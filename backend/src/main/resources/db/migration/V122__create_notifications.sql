-- SKB v3 section 26.1: bilingual user-owned in-app notifications.
CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    recipient_user_id UUID NOT NULL REFERENCES app_users(id),
    type VARCHAR(50) NOT NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    message_en TEXT NOT NULL,
    message_ar TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'UNREAD',
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_notifications_type_valid CHECK (type IN (
        'ORDER', 'PAYMENT', 'COMPLAINT', 'SECURITY', 'MARKETING', 'SYSTEM')),
    CONSTRAINT ck_notifications_status_valid CHECK (status IN ('UNREAD', 'READ')),
    CONSTRAINT ck_notifications_title_en_not_blank CHECK (btrim(title_en) <> ''),
    CONSTRAINT ck_notifications_title_ar_not_blank CHECK (btrim(title_ar) <> ''),
    CONSTRAINT ck_notifications_message_en_not_blank CHECK (btrim(message_en) <> ''),
    CONSTRAINT ck_notifications_message_ar_not_blank CHECK (btrim(message_ar) <> ''),
    CONSTRAINT ck_notifications_read_state CHECK (
        (status = 'UNREAD' AND read_at IS NULL)
        OR (status = 'READ' AND read_at IS NOT NULL AND read_at >= created_at)),
    CONSTRAINT ck_notifications_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_notifications_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_notifications_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_notifications_recipient_created
    ON notifications (recipient_user_id, created_at DESC) WHERE deleted_at IS NULL;

CREATE INDEX ix_notifications_recipient_unread
    ON notifications (recipient_user_id, status) WHERE deleted_at IS NULL;
