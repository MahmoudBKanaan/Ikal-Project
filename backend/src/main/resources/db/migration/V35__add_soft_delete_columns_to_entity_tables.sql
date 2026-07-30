-- =============================================================================
-- V35 — Add database soft-delete columns to every soft-deletable entity table
--
-- Authority: SKB v3 §34.5; SOFT_DELETE_STRATEGY; BaseEntity deleted_at/deleted_by.
--
-- Rule:
--   Soft-deletable entity tables MUST have:
--     deleted_at TIMESTAMPTZ
--     deleted_by UUID
--   Pair consistency:
--     ck_<table>_deleted_by_requires_deleted_at
--       CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL)
--     ck_<table>_deleted_at_requires_deleted_by
--       CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL)
--
-- Soft-deletable (this migration):
--   ikal_companies, brands, legal_entities, app_users, roles, permissions,
--   role_permissions, user_roles, access_scopes, user_access_scopes,
--   departments, cost_centers, outlets, kitchens, brand_kitchens,
--   legal_entity_certificates
--
-- NOT soft-deletable (append-only / event logs — no deleted_at/deleted_by):
--   audit_events, security_events
--
-- History: V4/V5 foundation; V9–V12 security links; V21–V23 org ops; V25 certs.
-- This migration is the explicit SKB repair item: idempotent ensure + comments.
-- Physical DELETE is not default business behavior.
-- =============================================================================

-- Helper pattern per table: ADD COLUMN IF NOT EXISTS + pair CHECKs if missing

-- -----------------------------------------------------------------------------
-- ikal_companies
-- -----------------------------------------------------------------------------
ALTER TABLE ikal_companies
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_ikal_companies_deleted_by_requires_deleted_at') THEN
        ALTER TABLE ikal_companies
            ADD CONSTRAINT ck_ikal_companies_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_ikal_companies_deleted_at_requires_deleted_by') THEN
        ALTER TABLE ikal_companies
            ADD CONSTRAINT ck_ikal_companies_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- brands
-- -----------------------------------------------------------------------------
ALTER TABLE brands
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brands_deleted_by_requires_deleted_at') THEN
        ALTER TABLE brands
            ADD CONSTRAINT ck_brands_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brands_deleted_at_requires_deleted_by') THEN
        ALTER TABLE brands
            ADD CONSTRAINT ck_brands_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- legal_entities
-- -----------------------------------------------------------------------------
ALTER TABLE legal_entities
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entities_deleted_by_requires_deleted_at') THEN
        ALTER TABLE legal_entities
            ADD CONSTRAINT ck_legal_entities_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entities_deleted_at_requires_deleted_by') THEN
        ALTER TABLE legal_entities
            ADD CONSTRAINT ck_legal_entities_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- app_users
-- -----------------------------------------------------------------------------
ALTER TABLE app_users
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_users_deleted_by_requires_deleted_at') THEN
        ALTER TABLE app_users
            ADD CONSTRAINT ck_app_users_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_users_deleted_at_requires_deleted_by') THEN
        ALTER TABLE app_users
            ADD CONSTRAINT ck_app_users_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- roles
-- -----------------------------------------------------------------------------
ALTER TABLE roles
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_roles_deleted_by_requires_deleted_at') THEN
        ALTER TABLE roles
            ADD CONSTRAINT ck_roles_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_roles_deleted_at_requires_deleted_by') THEN
        ALTER TABLE roles
            ADD CONSTRAINT ck_roles_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- permissions
-- -----------------------------------------------------------------------------
ALTER TABLE permissions
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_permissions_deleted_by_requires_deleted_at') THEN
        ALTER TABLE permissions
            ADD CONSTRAINT ck_permissions_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_permissions_deleted_at_requires_deleted_by') THEN
        ALTER TABLE permissions
            ADD CONSTRAINT ck_permissions_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- role_permissions
-- -----------------------------------------------------------------------------
ALTER TABLE role_permissions
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_role_permissions_deleted_by_requires_deleted_at') THEN
        ALTER TABLE role_permissions
            ADD CONSTRAINT ck_role_permissions_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_role_permissions_deleted_at_requires_deleted_by') THEN
        ALTER TABLE role_permissions
            ADD CONSTRAINT ck_role_permissions_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- user_roles
-- -----------------------------------------------------------------------------
ALTER TABLE user_roles
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_roles_deleted_by_requires_deleted_at') THEN
        ALTER TABLE user_roles
            ADD CONSTRAINT ck_user_roles_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_roles_deleted_at_requires_deleted_by') THEN
        ALTER TABLE user_roles
            ADD CONSTRAINT ck_user_roles_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- access_scopes
-- -----------------------------------------------------------------------------
ALTER TABLE access_scopes
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_access_scopes_deleted_by_requires_deleted_at') THEN
        ALTER TABLE access_scopes
            ADD CONSTRAINT ck_access_scopes_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_access_scopes_deleted_at_requires_deleted_by') THEN
        ALTER TABLE access_scopes
            ADD CONSTRAINT ck_access_scopes_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- user_access_scopes
-- -----------------------------------------------------------------------------
ALTER TABLE user_access_scopes
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_access_scopes_deleted_by_requires_deleted_at') THEN
        ALTER TABLE user_access_scopes
            ADD CONSTRAINT ck_user_access_scopes_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_access_scopes_deleted_at_requires_deleted_by') THEN
        ALTER TABLE user_access_scopes
            ADD CONSTRAINT ck_user_access_scopes_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- departments
-- -----------------------------------------------------------------------------
ALTER TABLE departments
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_deleted_by_requires_deleted_at') THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_deleted_at_requires_deleted_by') THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- cost_centers
-- -----------------------------------------------------------------------------
ALTER TABLE cost_centers
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_cost_centers_deleted_by_requires_deleted_at') THEN
        ALTER TABLE cost_centers
            ADD CONSTRAINT ck_cost_centers_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_cost_centers_deleted_at_requires_deleted_by') THEN
        ALTER TABLE cost_centers
            ADD CONSTRAINT ck_cost_centers_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- outlets
-- -----------------------------------------------------------------------------
ALTER TABLE outlets
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_deleted_by_requires_deleted_at') THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_deleted_at_requires_deleted_by') THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- kitchens
-- -----------------------------------------------------------------------------
ALTER TABLE kitchens
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_kitchens_deleted_by_requires_deleted_at') THEN
        ALTER TABLE kitchens
            ADD CONSTRAINT ck_kitchens_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_kitchens_deleted_at_requires_deleted_by') THEN
        ALTER TABLE kitchens
            ADD CONSTRAINT ck_kitchens_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- brand_kitchens
-- -----------------------------------------------------------------------------
ALTER TABLE brand_kitchens
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brand_kitchens_deleted_by_requires_deleted_at') THEN
        ALTER TABLE brand_kitchens
            ADD CONSTRAINT ck_brand_kitchens_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brand_kitchens_deleted_at_requires_deleted_by') THEN
        ALTER TABLE brand_kitchens
            ADD CONSTRAINT ck_brand_kitchens_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- legal_entity_certificates
-- -----------------------------------------------------------------------------
ALTER TABLE legal_entity_certificates
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entity_certificates_deleted_by_requires_deleted_at') THEN
        ALTER TABLE legal_entity_certificates
            ADD CONSTRAINT ck_legal_entity_certificates_deleted_by_requires_deleted_at
                CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entity_certificates_deleted_at_requires_deleted_by') THEN
        ALTER TABLE legal_entity_certificates
            ADD CONSTRAINT ck_legal_entity_certificates_deleted_at_requires_deleted_by
                CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- Operator notes
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN brands.deleted_at IS
    'SKB v3: Add database soft-delete columns to every soft-deletable entity table (when set, row is soft-deleted).';
COMMENT ON COLUMN brands.deleted_by IS
    'SKB v3: Actor who soft-deleted the row; must be non-null when deleted_at is set.';
COMMENT ON COLUMN outlets.deleted_at IS
    'SKB v3: Soft-delete timestamp; pair with deleted_by (SOFT_DELETE_STRATEGY).';
COMMENT ON COLUMN kitchens.deleted_at IS
    'SKB v3: Soft-delete timestamp; pair with deleted_by (SOFT_DELETE_STRATEGY).';
