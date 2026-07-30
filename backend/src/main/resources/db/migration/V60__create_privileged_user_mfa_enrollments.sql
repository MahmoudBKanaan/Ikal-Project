-- SKB v3 §9.2: privileged internal users require MFA. Secrets remain in protected secret storage.
CREATE TABLE mfa_enrollments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES app_users(id),
    method VARCHAR(50) NOT NULL,
    credential_secret_ref VARCHAR(512) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    enrolled_at TIMESTAMPTZ NOT NULL,
    verified_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    CONSTRAINT ck_mfa_enrollments_method_valid CHECK (method IN ('TOTP', 'WEBAUTHN')),
    CONSTRAINT ck_mfa_enrollments_secret_ref CHECK (credential_secret_ref LIKE 'secret://%'),
    CONSTRAINT ck_mfa_enrollments_status_valid CHECK (status IN ('PENDING', 'ACTIVE', 'REVOKED')),
    CONSTRAINT ck_mfa_enrollments_lifecycle CHECK (
        (status = 'PENDING' AND verified_at IS NULL AND revoked_at IS NULL) OR
        (status = 'ACTIVE' AND verified_at IS NOT NULL AND revoked_at IS NULL) OR
        (status = 'REVOKED' AND revoked_at IS NOT NULL)),
    CONSTRAINT ck_mfa_enrollments_verified_after_enrolled CHECK (
        verified_at IS NULL OR verified_at >= enrolled_at),
    CONSTRAINT ck_mfa_enrollments_revoked_after_enrolled CHECK (
        revoked_at IS NULL OR revoked_at >= enrolled_at)
);

CREATE INDEX ix_mfa_enrollments_user_status ON mfa_enrollments (user_id, status);
CREATE UNIQUE INDEX uq_mfa_enrollments_active_user_method
    ON mfa_enrollments (user_id, method)
    WHERE status <> 'REVOKED';
