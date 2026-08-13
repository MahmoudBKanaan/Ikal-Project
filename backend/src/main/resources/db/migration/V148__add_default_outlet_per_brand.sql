ALTER TABLE outlets
    ADD COLUMN is_default BOOLEAN NOT NULL DEFAULT FALSE;

WITH ranked_active_outlets AS (
    SELECT id,
           row_number() OVER (
               PARTITION BY brand_id
               ORDER BY created_at, id
           ) AS position
    FROM outlets
    WHERE deleted_at IS NULL
      AND status = 'ACTIVE'
)
UPDATE outlets outlet
SET is_default = TRUE
FROM ranked_active_outlets ranked
WHERE outlet.id = ranked.id
  AND ranked.position = 1;

CREATE UNIQUE INDEX uq_outlets_one_default_per_brand
    ON outlets (brand_id)
    WHERE is_default = TRUE AND deleted_at IS NULL;

CREATE FUNCTION normalize_default_outlet()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.status <> 'ACTIVE' OR NEW.deleted_at IS NOT NULL THEN
        NEW.is_default := FALSE;
    ELSIF NOT EXISTS (
        SELECT 1
        FROM outlets existing
        WHERE existing.brand_id = NEW.brand_id
          AND existing.is_default = TRUE
          AND existing.deleted_at IS NULL
          AND existing.id <> NEW.id
    ) THEN
        NEW.is_default := TRUE;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_outlets_normalize_default
BEFORE INSERT OR UPDATE OF brand_id, status, is_default, deleted_at
ON outlets
FOR EACH ROW
EXECUTE FUNCTION normalize_default_outlet();

CREATE FUNCTION restore_missing_default_outlet()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    affected_brand_id UUID := OLD.brand_id;
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM outlets existing
        WHERE existing.brand_id = affected_brand_id
          AND existing.is_default = TRUE
          AND existing.status = 'ACTIVE'
          AND existing.deleted_at IS NULL
    ) THEN
        UPDATE outlets
        SET is_default = TRUE
        WHERE id = (
            SELECT replacement.id
            FROM outlets replacement
            WHERE replacement.brand_id = affected_brand_id
              AND replacement.status = 'ACTIVE'
              AND replacement.deleted_at IS NULL
            ORDER BY replacement.created_at, replacement.id
            LIMIT 1
        );
    END IF;
    RETURN NULL;
END;
$$;

CREATE TRIGGER trg_outlets_restore_default_after_update
AFTER UPDATE OF brand_id, status, is_default, deleted_at
ON outlets
FOR EACH ROW
EXECUTE FUNCTION restore_missing_default_outlet();

CREATE TRIGGER trg_outlets_restore_default_after_delete
AFTER DELETE
ON outlets
FOR EACH ROW
EXECUTE FUNCTION restore_missing_default_outlet();
