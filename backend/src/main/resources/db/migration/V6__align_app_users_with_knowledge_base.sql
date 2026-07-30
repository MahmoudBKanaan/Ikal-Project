ALTER TABLE app_users
    RENAME COLUMN external_subject TO identity_provider_subject;

ALTER TABLE app_users
    RENAME COLUMN full_name_en TO display_name;

ALTER TABLE app_users
    ADD COLUMN ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    ADD COLUMN phone VARCHAR(50),
    ADD COLUMN mfa_enabled BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN last_login_at TIMESTAMPTZ,
    ALTER COLUMN display_name SET NOT NULL;

ALTER TABLE app_users
    ADD CONSTRAINT ck_app_users_identity_provider_subject_not_blank
        CHECK (btrim(identity_provider_subject) <> ''),
    ADD CONSTRAINT ck_app_users_display_name_not_blank
        CHECK (btrim(display_name) <> '');

CREATE INDEX ix_app_users_ikal_company_id ON app_users (ikal_company_id);
