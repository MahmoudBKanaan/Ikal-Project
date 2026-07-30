-- =============================================================================
-- V30 — Add database constraints for valid status values where practical
--
-- Authority: SKB v3 §34; ENUM_STORAGE_STRATEGY; DATABASE_CONSTRAINTS_STRATEGY.
--
-- Rule: when a status column has a stable Java enum / fixed lifecycle set,
-- enforce allowed values at the database with CHECK (status IN (...)).
-- Non-blank checks (ck_*_status_not_blank) remain; this adds allowed-value
-- integrity for known enums only.
--
-- Where practical (this migration): tables with stable *Status enums in code.
-- Deferred: departments / cost_centers (free-form string status, no domain enum yet).
-- Expanding allowed values later requires a new Flyway migration.
-- =============================================================================

-- ikal_companies: CompanyStatus (ACTIVE, SUSPENDED)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_ikal_companies_status_valid'
    ) THEN
        ALTER TABLE ikal_companies
            ADD CONSTRAINT ck_ikal_companies_status_valid
                CHECK (status IN ('ACTIVE', 'SUSPENDED'));
    END IF;
END $$;

-- brands: BrandStatus (ACTIVE, INACTIVE)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_brands_status_valid'
    ) THEN
        ALTER TABLE brands
            ADD CONSTRAINT ck_brands_status_valid
                CHECK (status IN ('ACTIVE', 'INACTIVE'));
    END IF;
END $$;

-- legal_entities: LegalEntityStatus (ACTIVE, SUSPENDED)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entities_status_valid'
    ) THEN
        ALTER TABLE legal_entities
            ADD CONSTRAINT ck_legal_entities_status_valid
                CHECK (status IN ('ACTIVE', 'SUSPENDED'));
    END IF;
END $$;

-- app_users: UserStatus (ACTIVE, DISABLED)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_users_status_valid'
    ) THEN
        ALTER TABLE app_users
            ADD CONSTRAINT ck_app_users_status_valid
                CHECK (status IN ('ACTIVE', 'DISABLED'));
    END IF;
END $$;

-- roles: RoleStatus (ACTIVE, INACTIVE)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_roles_status_valid'
    ) THEN
        ALTER TABLE roles
            ADD CONSTRAINT ck_roles_status_valid
                CHECK (status IN ('ACTIVE', 'INACTIVE'));
    END IF;
END $$;

-- legal_entity_certificates: LegalEntityCertificateStatus (ACTIVE, EXPIRED)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_legal_entity_certificates_status_valid'
    ) THEN
        ALTER TABLE legal_entity_certificates
            ADD CONSTRAINT ck_legal_entity_certificates_status_valid
                CHECK (status IN ('ACTIVE', 'EXPIRED'));
    END IF;
END $$;

-- outlets: OutletStatus (ACTIVE, INACTIVE)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_outlets_status_valid'
    ) THEN
        ALTER TABLE outlets
            ADD CONSTRAINT ck_outlets_status_valid
                CHECK (status IN ('ACTIVE', 'INACTIVE'));
    END IF;
END $$;

-- kitchens: KitchenStatus (ACTIVE, INACTIVE)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_kitchens_status_valid'
    ) THEN
        ALTER TABLE kitchens
            ADD CONSTRAINT ck_kitchens_status_valid
                CHECK (status IN ('ACTIVE', 'INACTIVE'));
    END IF;
END $$;

-- brand_kitchens: BrandKitchenStatus (ACTIVE, INACTIVE)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_brand_kitchens_status_valid'
    ) THEN
        ALTER TABLE brand_kitchens
            ADD CONSTRAINT ck_brand_kitchens_status_valid
                CHECK (status IN ('ACTIVE', 'INACTIVE'));
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- Operator notes
-- -----------------------------------------------------------------------------
COMMENT ON CONSTRAINT ck_ikal_companies_status_valid ON ikal_companies IS
    'SKB v3: Add database constraints for valid status values where practical (CompanyStatus).';
COMMENT ON CONSTRAINT ck_brands_status_valid ON brands IS
    'SKB v3: Add database constraints for valid status values where practical (BrandStatus).';
COMMENT ON CONSTRAINT ck_legal_entities_status_valid ON legal_entities IS
    'SKB v3: Add database constraints for valid status values where practical (LegalEntityStatus).';
COMMENT ON CONSTRAINT ck_app_users_status_valid ON app_users IS
    'SKB v3: Add database constraints for valid status values where practical (UserStatus).';
COMMENT ON CONSTRAINT ck_roles_status_valid ON roles IS
    'SKB v3: Add database constraints for valid status values where practical (RoleStatus).';
COMMENT ON CONSTRAINT ck_legal_entity_certificates_status_valid ON legal_entity_certificates IS
    'SKB v3: Add database constraints for valid status values where practical (LegalEntityCertificateStatus).';
COMMENT ON CONSTRAINT ck_outlets_status_valid ON outlets IS
    'SKB v3: Add database constraints for valid status values where practical (OutletStatus).';
COMMENT ON CONSTRAINT ck_kitchens_status_valid ON kitchens IS
    'SKB v3: Add database constraints for valid status values where practical (KitchenStatus).';
COMMENT ON CONSTRAINT ck_brand_kitchens_status_valid ON brand_kitchens IS
    'SKB v3: Add database constraints for valid status values where practical (BrandKitchenStatus).';
