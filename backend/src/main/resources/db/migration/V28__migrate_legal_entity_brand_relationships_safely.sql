-- =============================================================================
-- V28 — Migrate existing legal entity relationships safely
--
-- Migrate existing legal entity relationships safely before removing or
-- relaxing legal_entities.brand_id (SKB §1.3 / §18.2; Migration Policy M-007).
--
-- Context:
--   * V27 expanded brands.legal_entity_id, backfilled once, then relaxed
--     legal_entities.brand_id NOT NULL (and outlets.legal_entity_id).
--   * This migration is the explicit, idempotent **data migration** pass for any
--     remaining gaps (e.g. rows that still only have the legacy reverse link).
--   * Does NOT drop legal_entities.brand_id (contract deferred).
--   * Does NOT delete or rewrite identity UUIDs.
--
-- Safety rules:
--   1) Only fill brands.legal_entity_id when it is still NULL.
--   2) Prefer non-soft-deleted legal entities and brands.
--   3) When multiple LEs reference the same brand_id, keep the oldest LE.
--   4) Never overwrite an existing brands.legal_entity_id.
--   5) Leave legal_entities.brand_id values intact for dual-read / audit trail.
--
-- Ensure all existing foreign keys remain valid after migration:
--   * No DROP CONSTRAINT / DROP TABLE / TRUNCATE / DELETE of parent rows.
--   * Brand LE backfill only assigns legal_entities.id values that exist.
--   * Outlet LE backfill only copies brands.legal_entity_id already FK-valid
--     (or null); never invents orphan UUIDs.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1) Primary pass: active (non-deleted) legal entities → brands
-- -----------------------------------------------------------------------------
UPDATE brands b
SET legal_entity_id = mapped.legal_entity_id
FROM (
    SELECT DISTINCT ON (le.brand_id)
        le.brand_id AS brand_id,
        le.id AS legal_entity_id
    FROM legal_entities le
    WHERE le.brand_id IS NOT NULL
      AND le.deleted_at IS NULL
    ORDER BY le.brand_id, le.created_at ASC NULLS LAST, le.id ASC
) mapped
WHERE b.id = mapped.brand_id
  AND b.legal_entity_id IS NULL
  AND b.deleted_at IS NULL;

-- -----------------------------------------------------------------------------
-- 2) Fallback pass: only when no active LE exists for the brand, allow a
--    soft-deleted LE mapping so historical ownership is not lost.
--    Still never overwrites a non-null brands.legal_entity_id.
-- -----------------------------------------------------------------------------
UPDATE brands b
SET legal_entity_id = mapped.legal_entity_id
FROM (
    SELECT DISTINCT ON (le.brand_id)
        le.brand_id AS brand_id,
        le.id AS legal_entity_id
    FROM legal_entities le
    WHERE le.brand_id IS NOT NULL
    ORDER BY le.brand_id,
             CASE WHEN le.deleted_at IS NULL THEN 0 ELSE 1 END,
             le.created_at ASC NULLS LAST,
             le.id ASC
) mapped
WHERE b.id = mapped.brand_id
  AND b.legal_entity_id IS NULL;

-- -----------------------------------------------------------------------------
-- 3) Optional outlet convenience backfill (safe): if an outlet has a brand and
--    no legal_entity_id, copy the brand's legal_entity_id when present.
--    Does not invent LE data; only copies an already-migrated brand link.
--    Ensure all existing foreign keys remain valid: target values already
--    satisfy fk on brands.legal_entity_id → legal_entities(id).
-- -----------------------------------------------------------------------------
UPDATE outlets o
SET legal_entity_id = b.legal_entity_id
FROM brands b
WHERE o.brand_id = b.id
  AND o.legal_entity_id IS NULL
  AND b.legal_entity_id IS NOT NULL
  AND (o.deleted_at IS NULL);

-- -----------------------------------------------------------------------------
-- 4) Operator notes (no structural change)
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN brands.legal_entity_id IS
    'SKB v3: optional legal entity ownership. Backfilled safely from legacy legal_entities.brand_id (V27/V28). Never overwrite when already set.';

COMMENT ON COLUMN legal_entities.brand_id IS
    'SKB v3: legacy optional reverse link. Migrated relationships use brands.legal_entity_id. Do not DROP until contract phase after dual-read window.';
