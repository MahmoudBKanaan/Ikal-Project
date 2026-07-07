ALTER TABLE ikal_companies
    ADD CONSTRAINT ck_ikal_companies_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);

ALTER TABLE brands
    ADD CONSTRAINT ck_brands_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);

ALTER TABLE legal_entities
    ADD CONSTRAINT ck_legal_entities_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);

ALTER TABLE app_users
    ADD CONSTRAINT ck_app_users_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);

ALTER TABLE roles
    ADD CONSTRAINT ck_roles_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);

ALTER TABLE permissions
    ADD CONSTRAINT ck_permissions_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
