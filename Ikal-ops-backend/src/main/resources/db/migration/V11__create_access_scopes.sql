CREATE TABLE access_scopes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    scope_type VARCHAR(50) NOT NULL,
    scope_id UUID NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_access_scopes_company_type_scope UNIQUE (ikal_company_id, scope_type, scope_id),
    CONSTRAINT ck_access_scopes_scope_type_not_blank CHECK (btrim(scope_type) <> ''),
    CONSTRAINT ck_access_scopes_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_access_scopes_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_access_scopes_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_access_scopes_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_access_scopes_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_access_scopes_ikal_company_id ON access_scopes (ikal_company_id);
CREATE INDEX ix_access_scopes_scope_lookup ON access_scopes (scope_type, scope_id);
CREATE INDEX ix_access_scopes_deleted_at ON access_scopes (deleted_at);
