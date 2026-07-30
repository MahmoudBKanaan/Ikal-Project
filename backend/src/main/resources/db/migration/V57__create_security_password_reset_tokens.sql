-- SKB v3 §9.5 / §15.2 / §16.4: hashed, expiring, one-time password reset tokens.
CREATE TABLE password_reset_tokens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES app_users(id),
    token_hash VARCHAR(64) NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    request_ip_address VARCHAR(64),
    CONSTRAINT uq_password_reset_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_password_reset_tokens_hash_sha256 CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_password_reset_tokens_expiry_after_issue CHECK (expires_at > issued_at),
    CONSTRAINT ck_password_reset_tokens_status_valid CHECK (
        status IN ('PENDING', 'USED', 'EXPIRED', 'REVOKED')
    ),
    CONSTRAINT ck_password_reset_tokens_lifecycle_consistent CHECK (
        (status = 'PENDING' AND used_at IS NULL AND revoked_at IS NULL)
        OR (status = 'USED' AND used_at IS NOT NULL AND revoked_at IS NULL)
        OR (status = 'EXPIRED' AND used_at IS NULL AND revoked_at IS NULL)
        OR (status = 'REVOKED' AND used_at IS NULL AND revoked_at IS NOT NULL)
    ),
    CONSTRAINT ck_password_reset_tokens_used_after_issue CHECK (used_at IS NULL OR used_at >= issued_at),
    CONSTRAINT ck_password_reset_tokens_revoked_after_issue CHECK (revoked_at IS NULL OR revoked_at >= issued_at)
);

CREATE INDEX ix_password_reset_tokens_user_status ON password_reset_tokens (user_id, status);
CREATE INDEX ix_password_reset_tokens_expires_at ON password_reset_tokens (expires_at);
