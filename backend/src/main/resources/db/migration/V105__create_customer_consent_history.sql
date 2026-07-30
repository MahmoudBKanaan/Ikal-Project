-- SKB v3 customer consent history: immutable grant/withdrawal evidence.
CREATE TABLE customer_consent_history (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    consent_id UUID NOT NULL REFERENCES customer_consents(id),
    type VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    source VARCHAR(100) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    actor_user_id UUID NOT NULL REFERENCES app_users(id),
    CONSTRAINT ck_customer_consent_history_type_valid CHECK (type IN (
        'CUSTOMER_PRIVACY_NOTICE', 'TERMS_AND_CONDITIONS', 'MARKETING', 'ANALYTICS_COOKIES')),
    CONSTRAINT ck_customer_consent_history_action_valid CHECK (action IN ('GRANTED', 'WITHDRAWN')),
    CONSTRAINT ck_customer_consent_history_source_not_blank CHECK (btrim(source) <> ''),
    CONSTRAINT ck_customer_consent_history_source_no_control_chars
        CHECK (source !~ '[[:cntrl:]]')
);

CREATE INDEX ix_customer_consent_history_customer_occurred
    ON customer_consent_history (customer_id, occurred_at DESC, id DESC);
CREATE INDEX ix_customer_consent_history_consent
    ON customer_consent_history (consent_id, occurred_at DESC);

CREATE OR REPLACE FUNCTION prevent_customer_consent_history_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'customer_consent_history is append-only';
END;
$$;

CREATE TRIGGER trg_customer_consent_history_prevent_update
    BEFORE UPDATE ON customer_consent_history FOR EACH ROW
    EXECUTE FUNCTION prevent_customer_consent_history_mutation();
CREATE TRIGGER trg_customer_consent_history_prevent_delete
    BEFORE DELETE ON customer_consent_history FOR EACH ROW
    EXECUTE FUNCTION prevent_customer_consent_history_mutation();
CREATE TRIGGER trg_customer_consent_history_prevent_truncate
    BEFORE TRUNCATE ON customer_consent_history FOR EACH STATEMENT
    EXECUTE FUNCTION prevent_customer_consent_history_mutation();
