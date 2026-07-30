-- =============================================================================
-- V33 — Add database constraints for nonnegative quantity values
--
-- Authority: SKB v3 §18.5 (Kitchen.capacityLevel), §20.2 (OrderItem.quantity),
--            §34 database integrity; DATABASE_CONSTRAINTS_STRATEGY.
--
-- Rule:
--   Quantity-like values default to non-negative: value >= 0
--   Integer counts (order qty, capacity): INTEGER / BIGINT
--   Precise quantities (inventory weights, partial units): NUMERIC(19, 4)
--
-- Naming for table-level CHECKs:
--   ck_<table>_<column>_non_negative
--   e.g. ck_kitchens_capacity_level_non_negative
--        CHECK (capacity_level IS NULL OR capacity_level >= 0)
--   e.g. ck_order_items_quantity_non_negative
--        CHECK (quantity >= 0)   -- or > 0 when zero is invalid for the domain
--
-- Positive vs nonnegative:
--   Default DB rule is nonnegative (>= 0). Services may still require quantity > 0
--   for order lines; stock deltas may be signed at the movement layer only.
--
-- Not quantity (do not use these domains):
--   * version (optimistic lock) — separate rule / #115
--   * signed stock movement deltas / journal quantities when domain requires negatives
--
-- Current tables:
--   kitchens.capacity_level — first constrained in V23; ensured here.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Reusable domains
-- -----------------------------------------------------------------------------

-- Integer nonnegative quantity (counts, capacity levels, line quantities)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'ikal_nonnegative_int_quantity'
          AND n.nspname = 'public'
    ) THEN
        EXECUTE $domain$
            CREATE DOMAIN ikal_nonnegative_int_quantity AS INTEGER
                CONSTRAINT ck_ikal_nonnegative_int_quantity_value
                    CHECK (VALUE >= 0)
        $domain$;
    END IF;
END $$;

COMMENT ON DOMAIN ikal_nonnegative_int_quantity IS
    'SKB v3: Add database constraints for nonnegative quantity values. INTEGER VALUE >= 0 (order qty, capacity). Prefer domain or ck_<table>_<column>_non_negative.';

-- Precise nonnegative quantity (weights, fractional inventory units)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'ikal_nonnegative_quantity'
          AND n.nspname = 'public'
    ) THEN
        EXECUTE $domain$
            CREATE DOMAIN ikal_nonnegative_quantity AS NUMERIC(19, 4)
                CONSTRAINT ck_ikal_nonnegative_quantity_value
                    CHECK (VALUE >= 0)
        $domain$;
    END IF;
END $$;

COMMENT ON DOMAIN ikal_nonnegative_quantity IS
    'SKB v3: Add database constraints for nonnegative quantity values. NUMERIC(19,4) VALUE >= 0 for precise quantities. Signed stock deltas must not use this domain.';

-- -----------------------------------------------------------------------------
-- Ensure existing quantity-like column constraints (kitchens.capacity_level)
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_kitchens_capacity_level_non_negative'
    ) THEN
        ALTER TABLE kitchens
            ADD CONSTRAINT ck_kitchens_capacity_level_non_negative
                CHECK (capacity_level IS NULL OR capacity_level >= 0);
    END IF;
END $$;

COMMENT ON CONSTRAINT ck_kitchens_capacity_level_non_negative ON kitchens IS
    'SKB v3: Add database constraints for nonnegative quantity values (capacity_level).';

COMMENT ON COLUMN kitchens.capacity_level IS
    'Optional capacity level; nonnegative when set. CHECK ck_kitchens_capacity_level_non_negative.';
