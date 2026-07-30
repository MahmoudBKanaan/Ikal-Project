-- SKB v3 §16.3: local password material is isolated from AppUser and stores hashes only.
CREATE TABLE password_credentials (
    user_id UUID PRIMARY KEY REFERENCES app_users(id),
    password_hash VARCHAR(512) NOT NULL,
    changed_at TIMESTAMPTZ NOT NULL,
    force_reset BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT ck_password_credentials_password_hash_not_blank CHECK (btrim(password_hash) <> '')
);
