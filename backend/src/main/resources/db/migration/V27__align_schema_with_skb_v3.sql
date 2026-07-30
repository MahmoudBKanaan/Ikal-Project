-- =============================================================================
-- V27 — Align existing schema with SKB v3 (expand → migrate data → relax)
--
-- Create a new Flyway migration to align the existing schema with SKB v3.
--
-- Authority: SKB v3 §1.3, §18.2–§18.4, §34, §36; Migration Policy expand–contract.
--
-- Corrected model:
--   * LegalEntity is not equal to Brand.
--   * A legal entity may own zero, one, or many brands (optional association).
--   * Brand may link to a legal entity when legal/tax data is required (nullable).
--   * Outlet may exist without a legal entity (nullable legal_entity_id).
--   * legal_entities.brand_id is no longer a mandatory identity field.
--
-- Data preservation:
--   * No DROP of columns or tables (contract deferred).
--   * Existing legal_entities.brand_id values retained (nullable going forward).
--   * brands.legal_entity_id backfilled from the inverse legacy relationship.
--
-- Ensure all existing foreign keys remain valid after migration:
--   * Do NOT DROP existing FK constraints.
--   * Do NOT DELETE/TRUNCATE parent rows that children reference.
--   * Backfill brands.legal_entity_id only from legal_entities.id (valid parents).
--   * New fk_brands_legal_entity is added after backfill from valid LE ids.
--   * Relaxing NOT NULL on brand_id / outlets.legal_entity_id does not break FKs.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1) Ensure Brand can link to a legal entity when needed (SKB §18.3)
--    Ensure one legal entity can own multiple brands (non-unique FK column).
--    Expand: nullable brands.legal_entity_id (optional ownership direction).
-- -----------------------------------------------------------------------------
-- Ensure Brand can link to a legal entity when needed
-- Ensure a brand can exist without legal entity data (column is nullable; no NOT NULL)
-- Ensure one legal entity can own multiple brands (do NOT add UNIQUE on legal_entity_id)
ALTER TABLE brands
    ADD COLUMN IF NOT EXISTS legal_entity_id UUID;

-- -----------------------------------------------------------------------------
-- 2) Migrate data: copy legacy LE → brand ownership onto brands.legal_entity_id
--    Old model required legal_entities.brand_id; prefer oldest LE per brand.
--    Ensure all existing foreign keys remain valid after migration:
--    legal_entity_id values are only ever set to an existing legal_entities.id.
-- -----------------------------------------------------------------------------
UPDATE brands b
SET legal_entity_id = mapped.legal_entity_id
FROM (
    SELECT DISTINCT ON (le.brand_id)
        le.brand_id AS brand_id,
        le.id AS legal_entity_id
    FROM legal_entities le
    WHERE le.brand_id IS NOT NULL
    ORDER BY le.brand_id, le.created_at ASC NULLS LAST, le.id ASC
) mapped
WHERE b.id = mapped.brand_id
  AND b.legal_entity_id IS NULL;

-- -----------------------------------------------------------------------------
-- 3) Constrain the new brand → legal entity link (nullable FK + scope index)
--    Index only — no UNIQUE: one legal entity can own multiple brands.
--    Ensure all existing foreign keys remain valid: ADD only after backfill;
--    nullable column allows unlinked brands; non-null values already valid LEs.
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_brands_legal_entity'
    ) THEN
        ALTER TABLE brands
            ADD CONSTRAINT fk_brands_legal_entity
                FOREIGN KEY (legal_entity_id) REFERENCES legal_entities (id);
    END IF;
END $$;

-- Add indexes for brands.legal_entity_id (SKB §34 scope indexes; multi-brand ownership).
-- Non-unique index: supports LE → many brands queries; never UNIQUE.
CREATE INDEX IF NOT EXISTS ix_brands_legal_entity_id ON brands (legal_entity_id);

-- -----------------------------------------------------------------------------
-- 4) Ensure legal_entities has no mandatory brand relationship (SKB §1.3 / §18.2)
--    V1 created brand_id NOT NULL; relax only — keep column for dual-read.
-- -----------------------------------------------------------------------------
-- Ensure legal_entities has no mandatory brand relationship
ALTER TABLE legal_entities
    ALTER COLUMN brand_id DROP NOT NULL;

-- -----------------------------------------------------------------------------
-- 5) Make outlets.legal_entity_id nullable (SKB §18.4)
--    Ensure an outlet can exist without legal entity data.
--    V23 created the column as NOT NULL; this step relaxes the constraint.
--    brand_id remains required; legal_entity_id becomes optional.
-- -----------------------------------------------------------------------------
-- Make outlets.legal_entity_id nullable
-- Ensure an outlet can exist without legal entity data
ALTER TABLE outlets
    ALTER COLUMN legal_entity_id DROP NOT NULL;

-- Add indexes for outlets.legal_entity_id (ensure present after V23; idempotent).
CREATE INDEX IF NOT EXISTS ix_outlets_legal_entity_id ON outlets (legal_entity_id);

-- -----------------------------------------------------------------------------
-- 6) Documentation comments for operators / agents
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN brands.legal_entity_id IS
    'SKB v3: Ensure a brand can exist without legal entity data (nullable). Ensure Brand can link when needed. Ensure one LE can own multiple brands (non-unique). Brand is not a legal entity.';

COMMENT ON COLUMN legal_entities.brand_id IS
    'SKB v3: Ensure legal_entities has no mandatory brand relationship. Legacy optional reverse link only. Prefer brands.legal_entity_id.';

COMMENT ON COLUMN outlets.legal_entity_id IS
    'SKB v3: Ensure an outlet can exist without legal entity data (nullable). Make outlets.legal_entity_id nullable. brand_id remains required.';
