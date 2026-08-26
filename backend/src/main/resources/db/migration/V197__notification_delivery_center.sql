-- KB §29 / §61.37: durable management notification dispatch and append-only delivery attempts.
CREATE TABLE notification_dispatches (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    notification_id UUID NOT NULL UNIQUE REFERENCES notifications(id),
    template_id UUID NOT NULL REFERENCES notification_templates(id),
    channel VARCHAR(30) NOT NULL,
    locale VARCHAR(2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(1000),
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_notification_dispatch_channel CHECK (
        channel IN ('IN_APP','EMAIL','SMS','WHATSAPP','PUSH')),
    CONSTRAINT ck_notification_dispatch_locale CHECK (locale IN ('ar','en')),
    CONSTRAINT ck_notification_dispatch_status CHECK (status IN ('PENDING','SENT','FAILED')),
    CONSTRAINT ck_notification_dispatch_attempts CHECK (attempt_count >= 0),
    CONSTRAINT ck_notification_dispatch_state CHECK (
        (status = 'PENDING' AND attempt_count = 0 AND sent_at IS NULL)
        OR (status = 'SENT' AND attempt_count > 0 AND sent_at IS NOT NULL AND last_error IS NULL)
        OR (status = 'FAILED' AND attempt_count > 0 AND sent_at IS NULL AND last_error IS NOT NULL)),
    CONSTRAINT ck_notification_dispatch_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE notification_delivery_attempts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    dispatch_id UUID NOT NULL REFERENCES notification_dispatches(id),
    attempt_number INTEGER NOT NULL,
    channel VARCHAR(30) NOT NULL,
    provider VARCHAR(80) NOT NULL,
    destination_masked VARCHAR(512),
    status VARCHAR(20) NOT NULL,
    external_id VARCHAR(255),
    last_error VARCHAR(1000),
    attempted_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    CONSTRAINT uq_notification_delivery_attempt UNIQUE (dispatch_id, attempt_number),
    CONSTRAINT ck_notification_attempt_number CHECK (attempt_number > 0),
    CONSTRAINT ck_notification_attempt_channel CHECK (
        channel IN ('IN_APP','EMAIL','SMS','WHATSAPP','PUSH')),
    CONSTRAINT ck_notification_attempt_status CHECK (status IN ('SENT','FAILED')),
    CONSTRAINT ck_notification_attempt_result CHECK (
        (status = 'SENT' AND external_id IS NOT NULL AND last_error IS NULL)
        OR (status = 'FAILED' AND external_id IS NULL AND last_error IS NOT NULL))
);

CREATE TABLE notification_local_inbox (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    delivery_attempt_id UUID NOT NULL UNIQUE REFERENCES notification_delivery_attempts(id),
    notification_id UUID NOT NULL REFERENCES notifications(id),
    channel VARCHAR(30) NOT NULL,
    locale VARCHAR(2) NOT NULL,
    destination VARCHAR(1024) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_notification_local_inbox_channel CHECK (
        channel IN ('IN_APP','EMAIL','SMS','WHATSAPP','PUSH')),
    CONSTRAINT ck_notification_local_inbox_locale CHECK (locale IN ('ar','en')),
    CONSTRAINT ck_notification_local_inbox_content CHECK (
        btrim(destination) <> '' AND btrim(title) <> '' AND btrim(body) <> '')
);

CREATE TABLE notification_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_notification_command_key UNIQUE (ikal_company_id, idempotency_key)
);

CREATE INDEX ix_notification_dispatch_search
    ON notification_dispatches (ikal_company_id, created_at DESC, status);
CREATE INDEX ix_notification_attempt_dispatch
    ON notification_delivery_attempts (dispatch_id, attempt_number DESC);
CREATE INDEX ix_notification_local_inbox_search
    ON notification_local_inbox (ikal_company_id, received_at DESC, channel);

CREATE OR REPLACE FUNCTION protect_notification_delivery_attempt() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'notification delivery attempts are append-only';
END;
$$;
CREATE TRIGGER trg_notification_attempt_immutable
    BEFORE UPDATE OR DELETE ON notification_delivery_attempts
    FOR EACH ROW EXECUTE FUNCTION protect_notification_delivery_attempt();
CREATE TRIGGER trg_notification_attempt_no_truncate
    BEFORE TRUNCATE ON notification_delivery_attempts
    FOR EACH STATEMENT EXECUTE FUNCTION protect_notification_delivery_attempt();

CREATE OR REPLACE FUNCTION protect_notification_local_inbox() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'local notification inbox records are immutable';
END;
$$;
CREATE TRIGGER trg_notification_local_inbox_immutable
    BEFORE UPDATE OR DELETE ON notification_local_inbox
    FOR EACH ROW EXECUTE FUNCTION protect_notification_local_inbox();
CREATE TRIGGER trg_notification_local_inbox_no_truncate
    BEFORE TRUNCATE ON notification_local_inbox
    FOR EACH STATEMENT EXECUTE FUNCTION protect_notification_local_inbox();
