-- SKB v3 §9.2: durable account lock/risk escalation after repeated login failures.
ALTER TABLE app_users
    ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN login_locked_until TIMESTAMPTZ,
    ADD CONSTRAINT ck_app_users_failed_login_attempts_non_negative CHECK (failed_login_attempts >= 0);

CREATE INDEX ix_app_users_login_locked_until
    ON app_users (login_locked_until)
    WHERE login_locked_until IS NOT NULL;
