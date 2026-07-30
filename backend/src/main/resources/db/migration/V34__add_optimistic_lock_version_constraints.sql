-- =============================================================================
-- V34 — Add database constraints for optimistic-lock version values
--
-- Authority: SKB v3 §34; OPTIMISTIC_LOCKING_STRATEGY; BaseEntity @Version.
--
-- Rule:
--   Mutable entity tables use version BIGINT NOT NULL DEFAULT 0
--   CHECK (version >= 0) — never negative
--   New rows start at 0; JPA @Version increments on successful update
--
-- Naming:
--   ck_<table>_version_non_negative
--
-- Append-only event tables (audit_events, security_events) do not use optimistic
-- lock version unless they become mutable.
--
-- Quantity vs version:
--   version is NOT a business quantity (see V33). This migration owns version
--   integrity only.
--
-- History: V4 / V9–V12 / V21–V23 / V25 already define most CHECKs. This migration
-- is the explicit SKB repair item: reusable domain + idempotent ensure + comments.
-- =============================================================================

-- Reusable domain for optimistic-lock version columns
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'ikal_optimistic_lock_version'
          AND n.nspname = 'public'
    ) THEN
        EXECUTE $domain$
            CREATE DOMAIN ikal_optimistic_lock_version AS BIGINT
                CONSTRAINT ck_ikal_optimistic_lock_version_value
                    CHECK (VALUE >= 0)
        $domain$;
    END IF;
END $$;

COMMENT ON DOMAIN ikal_optimistic_lock_version IS
    'SKB v3: Add database constraints for optimistic-lock version values. BIGINT VALUE >= 0, default 0. Prefer domain or ck_<table>_version_non_negative. Not a business quantity.';

-- Helper: add version non-negative CHECK if missing
-- (repeated DO blocks keep migration portable without custom procedures)

-- ikal_companies
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_ikal_companies_version_non_negative') THEN
        ALTER TABLE ikal_companies
            ADD CONSTRAINT ck_ikal_companies_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- brands
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brands_version_non_negative') THEN
        ALTER TABLE brands
            ADD CONSTRAINT ck_brands_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- legal_entities
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entities_version_non_negative') THEN
        ALTER TABLE legal_entities
            ADD CONSTRAINT ck_legal_entities_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- app_users
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_users_version_non_negative') THEN
        ALTER TABLE app_users
            ADD CONSTRAINT ck_app_users_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- roles
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_roles_version_non_negative') THEN
        ALTER TABLE roles
            ADD CONSTRAINT ck_roles_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- permissions
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_permissions_version_non_negative') THEN
        ALTER TABLE permissions
            ADD CONSTRAINT ck_permissions_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- role_permissions
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_role_permissions_version_non_negative') THEN
        ALTER TABLE role_permissions
            ADD CONSTRAINT ck_role_permissions_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- user_roles
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_roles_version_non_negative') THEN
        ALTER TABLE user_roles
            ADD CONSTRAINT ck_user_roles_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- access_scopes
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_access_scopes_version_non_negative') THEN
        ALTER TABLE access_scopes
            ADD CONSTRAINT ck_access_scopes_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- user_access_scopes
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_user_access_scopes_version_non_negative') THEN
        ALTER TABLE user_access_scopes
            ADD CONSTRAINT ck_user_access_scopes_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- departments
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_version_non_negative') THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- cost_centers
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_cost_centers_version_non_negative') THEN
        ALTER TABLE cost_centers
            ADD CONSTRAINT ck_cost_centers_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- outlets
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_version_non_negative') THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- kitchens
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_kitchens_version_non_negative') THEN
        ALTER TABLE kitchens
            ADD CONSTRAINT ck_kitchens_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- brand_kitchens
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_brand_kitchens_version_non_negative') THEN
        ALTER TABLE brand_kitchens
            ADD CONSTRAINT ck_brand_kitchens_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- legal_entity_certificates
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entity_certificates_version_non_negative') THEN
        ALTER TABLE legal_entity_certificates
            ADD CONSTRAINT ck_legal_entity_certificates_version_non_negative CHECK (version >= 0);
    END IF;
END $$;

-- Operator notes on representative foundation tables
COMMENT ON CONSTRAINT ck_ikal_companies_version_non_negative ON ikal_companies IS
    'SKB v3: Add database constraints for optimistic-lock version values (version >= 0).';
COMMENT ON CONSTRAINT ck_brands_version_non_negative ON brands IS
    'SKB v3: Add database constraints for optimistic-lock version values (version >= 0).';
COMMENT ON CONSTRAINT ck_legal_entities_version_non_negative ON legal_entities IS
    'SKB v3: Add database constraints for optimistic-lock version values (version >= 0).';
COMMENT ON CONSTRAINT ck_app_users_version_non_negative ON app_users IS
    'SKB v3: Add database constraints for optimistic-lock version values (version >= 0).';
COMMENT ON CONSTRAINT ck_outlets_version_non_negative ON outlets IS
    'SKB v3: Add database constraints for optimistic-lock version values (version >= 0).';
COMMENT ON CONSTRAINT ck_kitchens_version_non_negative ON kitchens IS
    'SKB v3: Add database constraints for optimistic-lock version values (version >= 0).';
