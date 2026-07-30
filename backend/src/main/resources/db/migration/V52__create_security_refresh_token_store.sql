-- SKB v3 §9.5 / §15.2: server-side refresh-token rotation store; raw tokens are never persisted.
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES app_users(id),
    token_hash VARCHAR(64) NOT NULL,
    token_family_id UUID NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    last_used_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    replaced_by_token_id UUID REFERENCES refresh_tokens(id),
    revocation_reason VARCHAR(255),
    CONSTRAINT uq_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_refresh_tokens_token_hash_sha256 CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_refresh_tokens_expiry_after_issue CHECK (expires_at > issued_at),
    CONSTRAINT ck_refresh_tokens_last_used_after_issue CHECK (last_used_at IS NULL OR last_used_at >= issued_at),
    CONSTRAINT ck_refresh_tokens_revoked_after_issue CHECK (revoked_at IS NULL OR revoked_at >= issued_at),
    CONSTRAINT ck_refresh_tokens_revocation_reason_pair CHECK (
        (revoked_at IS NULL AND revocation_reason IS NULL)
        OR (revoked_at IS NOT NULL AND btrim(revocation_reason) <> '')
    )
);

CREATE INDEX ix_refresh_tokens_user_active ON refresh_tokens (user_id) WHERE revoked_at IS NULL;
CREATE INDEX ix_refresh_tokens_family_id ON refresh_tokens (token_family_id);
CREATE INDEX ix_refresh_tokens_expires_at ON refresh_tokens (expires_at);
