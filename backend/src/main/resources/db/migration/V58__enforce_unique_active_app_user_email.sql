-- SKB v3 §36: a user email is unique; case changes must not create a second active account.
CREATE UNIQUE INDEX uq_app_users_active_email_ci
    ON app_users (lower(email))
    WHERE deleted_at IS NULL;
