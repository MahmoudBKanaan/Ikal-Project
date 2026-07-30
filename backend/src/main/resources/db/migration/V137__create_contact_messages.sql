-- SKB v3: public contact messages are tenant-scoped user-generated text and sender PII.
CREATE TABLE contact_messages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    sender_name VARCHAR(255) NOT NULL,
    sender_email VARCHAR(255),
    sender_phone VARCHAR(50),
    subject VARCHAR(255),
    message_body TEXT NOT NULL,
    source_page VARCHAR(500),
    source_app VARCHAR(100),
    status VARCHAR(30) NOT NULL DEFAULT 'NEW',
    submitted_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_contact_messages_status CHECK (status IN ('NEW','IN_REVIEW','RESOLVED','SPAM')),
    CONSTRAINT ck_contact_messages_sender_name_not_blank CHECK (btrim(sender_name) <> ''),
    CONSTRAINT ck_contact_messages_sender_email_not_blank CHECK
        (sender_email IS NULL OR btrim(sender_email) <> ''),
    CONSTRAINT ck_contact_messages_sender_email_format CHECK
        (sender_email IS NULL OR sender_email ~* '^[A-Z0-9.!#$%&''*+/=?^_`{|}~-]+@[A-Z0-9-]+(\.[A-Z0-9-]+)+$'),
    CONSTRAINT ck_contact_messages_sender_phone_not_blank CHECK
        (sender_phone IS NULL OR btrim(sender_phone) <> ''),
    CONSTRAINT ck_contact_messages_sender_phone_format CHECK
        (sender_phone IS NULL OR sender_phone ~ '^[+0-9٠-٩۰-۹() .-]+$'),
    CONSTRAINT ck_contact_messages_subject_not_blank CHECK (subject IS NULL OR btrim(subject) <> ''),
    CONSTRAINT ck_contact_messages_message_body_not_blank CHECK (btrim(message_body) <> ''),
    CONSTRAINT ck_contact_messages_source_page_not_blank CHECK
        (source_page IS NULL OR btrim(source_page) <> ''),
    CONSTRAINT ck_contact_messages_source_app_not_blank CHECK
        (source_app IS NULL OR btrim(source_app) <> ''),
    CONSTRAINT ck_contact_messages_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_contact_messages_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_contact_messages_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_contact_messages_company_status_submitted
    ON contact_messages (ikal_company_id, status, submitted_at DESC)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_contact_messages_sender_email
    ON contact_messages (lower(sender_email)) WHERE deleted_at IS NULL;
