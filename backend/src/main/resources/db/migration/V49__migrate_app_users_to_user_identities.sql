-- SKB v3 §16.1 / §16.2: provider identities are separate from the application user.
CREATE TABLE user_identities (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES app_users(id),
    provider VARCHAR(50) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(50),
    verified BOOLEAN NOT NULL DEFAULT false,
    linked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_user_identities_provider_subject UNIQUE (provider, provider_subject),
    CONSTRAINT ck_user_identities_provider_valid CHECK (
        provider IN ('LOCAL_PASSWORD', 'GOOGLE', 'APPLE', 'SAUDI_MOBILE', 'WHATSAPP_OTP')
    ),
    CONSTRAINT ck_user_identities_provider_subject_not_blank CHECK (btrim(provider_subject) <> '')
);

CREATE INDEX ix_user_identities_user_id ON user_identities (user_id);
CREATE INDEX ix_user_identities_provider_subject ON user_identities (provider_subject);

-- The legacy column did not record a provider. Preserve every subject under the internal provider
-- so no existing account loses its authentication link; it can later be relinked explicitly.
INSERT INTO user_identities (user_id, provider, provider_subject, email, phone, verified, linked_at)
SELECT id, 'LOCAL_PASSWORD', identity_provider_subject, email, phone, true, created_at
FROM app_users
WHERE identity_provider_subject IS NOT NULL;

ALTER TABLE app_users
    DROP CONSTRAINT ck_app_users_identity_provider_subject_not_blank,
    DROP COLUMN identity_provider_subject;
