-- SKB v3 §16.4: OTP challenges store hashes only and have bounded lifecycle state.
CREATE TABLE otp_verifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    phone VARCHAR(50) NOT NULL,
    purpose VARCHAR(50) NOT NULL,
    otp_hash VARCHAR(512) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    ip_address VARCHAR(64),
    CONSTRAINT ck_otp_verifications_phone_not_blank CHECK (btrim(phone) <> ''),
    CONSTRAINT ck_otp_verifications_purpose_valid CHECK (
        purpose IN ('LOGIN', 'REGISTER', 'PASSWORD_RESET', 'PHONE_VERIFY')
    ),
    CONSTRAINT ck_otp_verifications_otp_hash_not_blank CHECK (btrim(otp_hash) <> ''),
    CONSTRAINT ck_otp_verifications_attempts_non_negative CHECK (attempts >= 0),
    CONSTRAINT ck_otp_verifications_status_valid CHECK (
        status IN ('PENDING', 'VERIFIED', 'EXPIRED', 'LOCKED')
    )
);

CREATE INDEX ix_otp_verifications_phone_purpose_status
    ON otp_verifications (phone, purpose, status);
CREATE INDEX ix_otp_verifications_expires_at ON otp_verifications (expires_at);
