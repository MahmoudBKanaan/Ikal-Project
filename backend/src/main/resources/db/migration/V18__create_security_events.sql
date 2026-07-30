CREATE TABLE security_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    actor_user_id UUID REFERENCES app_users(id),
    event_type VARCHAR(180) NOT NULL,
    risk_level VARCHAR(50) NOT NULL,
    ip_address VARCHAR(80),
    user_agent TEXT,
    request_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at TIMESTAMPTZ,
    resolved_by UUID REFERENCES app_users(id),
    CONSTRAINT ck_security_events_event_type_not_blank CHECK (btrim(event_type) <> ''),
    CONSTRAINT ck_security_events_risk_level_not_blank CHECK (btrim(risk_level) <> ''),
    CONSTRAINT ck_security_events_resolved_by_requires_resolved_at
        CHECK (resolved_by IS NULL OR resolved_at IS NOT NULL)
);

CREATE INDEX ix_security_events_ikal_company_id_created_at ON security_events (ikal_company_id, created_at);
CREATE INDEX ix_security_events_actor_user_id_created_at ON security_events (actor_user_id, created_at);
CREATE INDEX ix_security_events_request_id ON security_events (request_id);
CREATE INDEX ix_security_events_unresolved ON security_events (ikal_company_id, created_at)
    WHERE resolved_at IS NULL;
