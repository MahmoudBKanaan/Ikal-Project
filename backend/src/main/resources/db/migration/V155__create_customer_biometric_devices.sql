-- Customer device credentials for fingerprint unlock. The backend never stores
-- fingerprint templates; only a BCrypt hash of a device-generated secret.
CREATE TABLE biometric_devices (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES app_users(id),
    device_id UUID NOT NULL,
    credential_hash VARCHAR(512) NOT NULL,
    platform VARCHAR(16) NOT NULL,
    device_label VARCHAR(80),
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at TIMESTAMPTZ,
    revoked_by UUID,
    revocation_reason VARCHAR(255),
    CONSTRAINT uq_biometric_devices_device_id UNIQUE (device_id),
    CONSTRAINT ck_biometric_devices_platform
        CHECK (platform IN ('ANDROID', 'IOS', 'WEB', 'UNKNOWN')),
    CONSTRAINT ck_biometric_devices_credential_hash_present
        CHECK (btrim(credential_hash) <> ''),
    CONSTRAINT ck_biometric_devices_revocation_pair CHECK (
        (revoked_at IS NULL AND revoked_by IS NULL AND revocation_reason IS NULL)
        OR (revoked_at IS NOT NULL AND revocation_reason IS NOT NULL
            AND btrim(revocation_reason) <> '')
    )
);

CREATE UNIQUE INDEX uq_biometric_devices_active_user_device
    ON biometric_devices (user_id, device_id)
    WHERE revoked_at IS NULL;
CREATE INDEX ix_biometric_devices_user_active
    ON biometric_devices (user_id)
    WHERE revoked_at IS NULL;

CREATE TABLE biometric_challenges (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    device_id UUID NOT NULL REFERENCES biometric_devices(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    CONSTRAINT ck_biometric_challenges_expiry CHECK (expires_at > created_at),
    CONSTRAINT ck_biometric_challenges_consumed
        CHECK (consumed_at IS NULL OR consumed_at >= created_at)
);

CREATE INDEX ix_biometric_challenges_device_active
    ON biometric_challenges (device_id)
    WHERE consumed_at IS NULL;
