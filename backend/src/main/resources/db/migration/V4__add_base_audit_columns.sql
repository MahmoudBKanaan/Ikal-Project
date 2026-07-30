ALTER TABLE ikal_companies
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID,
    ADD COLUMN deleted_at TIMESTAMPTZ,
    ADD COLUMN deleted_by UUID,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_ikal_companies_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    ADD CONSTRAINT ck_ikal_companies_version_non_negative CHECK (version >= 0);

ALTER TABLE brands
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID,
    ADD COLUMN deleted_at TIMESTAMPTZ,
    ADD COLUMN deleted_by UUID,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_brands_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    ADD CONSTRAINT ck_brands_version_non_negative CHECK (version >= 0);

ALTER TABLE legal_entities
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID,
    ADD COLUMN deleted_at TIMESTAMPTZ,
    ADD COLUMN deleted_by UUID,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_legal_entities_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    ADD CONSTRAINT ck_legal_entities_version_non_negative CHECK (version >= 0);

ALTER TABLE app_users
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID,
    ADD COLUMN deleted_at TIMESTAMPTZ,
    ADD COLUMN deleted_by UUID,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_app_users_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    ADD CONSTRAINT ck_app_users_version_non_negative CHECK (version >= 0);

ALTER TABLE roles
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID,
    ADD COLUMN deleted_at TIMESTAMPTZ,
    ADD COLUMN deleted_by UUID,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_roles_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    ADD CONSTRAINT ck_roles_version_non_negative CHECK (version >= 0);

ALTER TABLE permissions
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID,
    ADD COLUMN deleted_at TIMESTAMPTZ,
    ADD COLUMN deleted_by UUID,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_permissions_updated_after_created CHECK (updated_at >= created_at),
    ADD CONSTRAINT ck_permissions_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    ADD CONSTRAINT ck_permissions_version_non_negative CHECK (version >= 0);

CREATE INDEX ix_ikal_companies_deleted_at ON ikal_companies (deleted_at);
CREATE INDEX ix_brands_deleted_at ON brands (deleted_at);
CREATE INDEX ix_legal_entities_deleted_at ON legal_entities (deleted_at);
CREATE INDEX ix_app_users_deleted_at ON app_users (deleted_at);
CREATE INDEX ix_roles_deleted_at ON roles (deleted_at);
CREATE INDEX ix_permissions_deleted_at ON permissions (deleted_at);
