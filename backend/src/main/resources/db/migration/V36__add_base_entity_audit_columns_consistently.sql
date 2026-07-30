-- =============================================================================
-- V36 — Add created_by, updated_by, deleted_by, created_at, updated_at,
--       deleted_at, and version consistently
--
-- Add created_by, updated_by, deleted_by, created_at, updated_at, deleted_at,
-- and version consistently.
--
-- Authority: SKB v3 §34; BaseEntity; TIMESTAMP_STANDARDS; SOFT_DELETE_STRATEGY;
--            OPTIMISTIC_LOCKING_STRATEGY; DATABASE_CONSTRAINTS_STRATEGY.
--
-- Full soft-deletable entity audit set (must be consistent):
--   created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
--   created_by  UUID
--   updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
--   updated_by  UUID
--   deleted_at  TIMESTAMPTZ
--   deleted_by  UUID
--   version     BIGINT NOT NULL DEFAULT 0
--
-- Companion CHECKs (when missing):
--   ck_<table>_updated_after_created
--   ck_<table>_deleted_by_requires_deleted_at
--   ck_<table>_deleted_at_requires_deleted_by
--   ck_<table>_version_non_negative
--
-- Soft-deletable tables covered (same set as V35):
--   ikal_companies, brands, legal_entities, app_users, roles, permissions,
--   role_permissions, user_roles, access_scopes, user_access_scopes,
--   departments, cost_centers, outlets, kitchens, brand_kitchens,
--   legal_entity_certificates
--
-- Append-only (NOT full BaseEntity audit set):
--   audit_events, security_events — created_at only (event time); no version /
--   soft-delete / updated_by lifecycle.
--
-- History: V1–V2 timestamps; V3 ordering CHECKs; V4/V5 audit + soft-delete;
--   V9–V12 / V21–V23 / V25 full create-time sets; V34 version; V35 soft-delete.
-- This migration is the explicit SKB consistency repair item.
-- =============================================================================

-- Reusable procedure-like pattern via DO blocks is avoided; explicit per-table
-- ALTER keeps Flyway SQL reviewable and matches project style.

-- -----------------------------------------------------------------------------
-- ikal_companies
-- -----------------------------------------------------------------------------
ALTER TABLE ikal_companies
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_ikal_companies_updated_after_created') THEN
        ALTER TABLE ikal_companies
            ADD CONSTRAINT ck_ikal_companies_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_ikal_companies_version_non_negative') THEN
        ALTER TABLE ikal_companies
            ADD CONSTRAINT ck_ikal_companies_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- brands
-- -----------------------------------------------------------------------------
ALTER TABLE brands
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brands_updated_after_created') THEN
        ALTER TABLE brands
            ADD CONSTRAINT ck_brands_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brands_version_non_negative') THEN
        ALTER TABLE brands
            ADD CONSTRAINT ck_brands_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- legal_entities
-- -----------------------------------------------------------------------------
ALTER TABLE legal_entities
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entities_updated_after_created') THEN
        ALTER TABLE legal_entities
            ADD CONSTRAINT ck_legal_entities_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entities_version_non_negative') THEN
        ALTER TABLE legal_entities
            ADD CONSTRAINT ck_legal_entities_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- app_users
-- -----------------------------------------------------------------------------
ALTER TABLE app_users
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_users_updated_after_created') THEN
        ALTER TABLE app_users
            ADD CONSTRAINT ck_app_users_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_users_version_non_negative') THEN
        ALTER TABLE app_users
            ADD CONSTRAINT ck_app_users_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- roles
-- -----------------------------------------------------------------------------
ALTER TABLE roles
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_roles_updated_after_created') THEN
        ALTER TABLE roles
            ADD CONSTRAINT ck_roles_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_roles_version_non_negative') THEN
        ALTER TABLE roles
            ADD CONSTRAINT ck_roles_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- permissions
-- -----------------------------------------------------------------------------
ALTER TABLE permissions
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_permissions_updated_after_created') THEN
        ALTER TABLE permissions
            ADD CONSTRAINT ck_permissions_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_permissions_version_non_negative') THEN
        ALTER TABLE permissions
            ADD CONSTRAINT ck_permissions_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- role_permissions
-- -----------------------------------------------------------------------------
ALTER TABLE role_permissions
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_role_permissions_updated_after_created') THEN
        ALTER TABLE role_permissions
            ADD CONSTRAINT ck_role_permissions_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_role_permissions_version_non_negative') THEN
        ALTER TABLE role_permissions
            ADD CONSTRAINT ck_role_permissions_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- user_roles
-- -----------------------------------------------------------------------------
ALTER TABLE user_roles
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_roles_updated_after_created') THEN
        ALTER TABLE user_roles
            ADD CONSTRAINT ck_user_roles_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_roles_version_non_negative') THEN
        ALTER TABLE user_roles
            ADD CONSTRAINT ck_user_roles_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- access_scopes
-- -----------------------------------------------------------------------------
ALTER TABLE access_scopes
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_access_scopes_updated_after_created') THEN
        ALTER TABLE access_scopes
            ADD CONSTRAINT ck_access_scopes_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_access_scopes_version_non_negative') THEN
        ALTER TABLE access_scopes
            ADD CONSTRAINT ck_access_scopes_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- user_access_scopes
-- -----------------------------------------------------------------------------
ALTER TABLE user_access_scopes
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_access_scopes_updated_after_created') THEN
        ALTER TABLE user_access_scopes
            ADD CONSTRAINT ck_user_access_scopes_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_access_scopes_version_non_negative') THEN
        ALTER TABLE user_access_scopes
            ADD CONSTRAINT ck_user_access_scopes_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- departments
-- -----------------------------------------------------------------------------
ALTER TABLE departments
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_updated_after_created') THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_version_non_negative') THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- cost_centers
-- -----------------------------------------------------------------------------
ALTER TABLE cost_centers
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_cost_centers_updated_after_created') THEN
        ALTER TABLE cost_centers
            ADD CONSTRAINT ck_cost_centers_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_cost_centers_version_non_negative') THEN
        ALTER TABLE cost_centers
            ADD CONSTRAINT ck_cost_centers_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- outlets
-- -----------------------------------------------------------------------------
ALTER TABLE outlets
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_updated_after_created') THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_version_non_negative') THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- kitchens
-- -----------------------------------------------------------------------------
ALTER TABLE kitchens
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_kitchens_updated_after_created') THEN
        ALTER TABLE kitchens
            ADD CONSTRAINT ck_kitchens_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_kitchens_version_non_negative') THEN
        ALTER TABLE kitchens
            ADD CONSTRAINT ck_kitchens_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- brand_kitchens
-- -----------------------------------------------------------------------------
ALTER TABLE brand_kitchens
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brand_kitchens_updated_after_created') THEN
        ALTER TABLE brand_kitchens
            ADD CONSTRAINT ck_brand_kitchens_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brand_kitchens_version_non_negative') THEN
        ALTER TABLE brand_kitchens
            ADD CONSTRAINT ck_brand_kitchens_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- legal_entity_certificates
-- -----------------------------------------------------------------------------
ALTER TABLE legal_entity_certificates
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_by UUID,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_by UUID,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entity_certificates_updated_after_created') THEN
        ALTER TABLE legal_entity_certificates
            ADD CONSTRAINT ck_legal_entity_certificates_updated_after_created CHECK (updated_at >= created_at);
    END IF;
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
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entity_certificates_version_non_negative') THEN
        ALTER TABLE legal_entity_certificates
            ADD CONSTRAINT ck_legal_entity_certificates_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- Operator notes
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN brands.created_at IS
    'SKB v3: BaseEntity audit — created_at (consistent with created_by, updated_*, deleted_*, version).';
COMMENT ON COLUMN brands.created_by IS
    'SKB v3: BaseEntity audit — created_by.';
COMMENT ON COLUMN brands.updated_at IS
    'SKB v3: BaseEntity audit — updated_at (>= created_at).';
COMMENT ON COLUMN brands.updated_by IS
    'SKB v3: BaseEntity audit — updated_by.';
COMMENT ON COLUMN brands.version IS
    'SKB v3: BaseEntity optimistic lock version (see V34).';
