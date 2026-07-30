-- =============================================================================
-- V29 — Add database constraints for nonblank bilingual names
--
-- Authority: SKB v3 §8.3, §34; DATABASE_CONSTRAINTS_STRATEGY.
--
-- Rule: bilingual required names (name_en/name_ar, legal_name_en/legal_name_ar)
-- must reject blank/whitespace-only values via CHECK (btrim(...) <> '').
--
-- Already present (V3 / V21–V23 / V26): companies, brands, legal entities (EN+AR),
-- outlets, kitchens, departments, cost centers.
--
-- This migration closes remaining gaps for optional-AR bilingual columns so that
-- when Arabic is stored it cannot be whitespace-only, and documents the rule.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- roles: name_en already has ck_roles_name_en_not_blank (V3).
-- name_ar is optional in domain; when present must be nonblank.
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_roles_name_ar_not_blank'
    ) THEN
        ALTER TABLE roles
            ADD CONSTRAINT ck_roles_name_ar_not_blank
                CHECK (name_ar IS NULL OR btrim(name_ar) <> '');
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- access_scopes: name_en already has ck_access_scopes_name_en_not_blank (V11).
-- name_ar optional; when present must be nonblank.
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_access_scopes_name_ar_not_blank'
    ) THEN
        ALTER TABLE access_scopes
            ADD CONSTRAINT ck_access_scopes_name_ar_not_blank
                CHECK (name_ar IS NULL OR btrim(name_ar) <> '');
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- Operator notes: inventory of nonblank bilingual name constraints
-- -----------------------------------------------------------------------------
COMMENT ON CONSTRAINT ck_ikal_companies_name_en_not_blank ON ikal_companies IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_en).';
COMMENT ON CONSTRAINT ck_ikal_companies_name_ar_not_blank ON ikal_companies IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_ar).';
COMMENT ON CONSTRAINT ck_brands_name_en_not_blank ON brands IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_en).';
COMMENT ON CONSTRAINT ck_brands_name_ar_not_blank ON brands IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_ar).';
COMMENT ON CONSTRAINT ck_legal_entities_legal_name_en_not_blank ON legal_entities IS
    'SKB v3: Add database constraints for nonblank bilingual names (legal_name_en).';
COMMENT ON CONSTRAINT ck_legal_entities_legal_name_ar_not_blank ON legal_entities IS
    'SKB v3: Add database constraints for nonblank bilingual names (legal_name_ar).';
COMMENT ON CONSTRAINT ck_outlets_name_en_not_blank ON outlets IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_en).';
COMMENT ON CONSTRAINT ck_outlets_name_ar_not_blank ON outlets IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_ar).';
COMMENT ON CONSTRAINT ck_kitchens_name_en_not_blank ON kitchens IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_en).';
COMMENT ON CONSTRAINT ck_kitchens_name_ar_not_blank ON kitchens IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_ar).';
COMMENT ON CONSTRAINT ck_roles_name_ar_not_blank ON roles IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_ar when present).';
COMMENT ON CONSTRAINT ck_access_scopes_name_ar_not_blank ON access_scopes IS
    'SKB v3: Add database constraints for nonblank bilingual names (name_ar when present).';
