CREATE TABLE user_access_scopes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES app_users(id),
    access_scope_id UUID NOT NULL REFERENCES access_scopes(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_access_scopes_user_scope UNIQUE (user_id, access_scope_id),
    CONSTRAINT ck_user_access_scopes_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_user_access_scopes_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_user_access_scopes_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_user_access_scopes_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_user_access_scopes_user_id ON user_access_scopes (user_id);
CREATE INDEX ix_user_access_scopes_access_scope_id ON user_access_scopes (access_scope_id);
CREATE INDEX ix_user_access_scopes_deleted_at ON user_access_scopes (deleted_at);
