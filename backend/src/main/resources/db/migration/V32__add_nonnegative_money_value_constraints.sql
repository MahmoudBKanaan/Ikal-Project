-- =============================================================================
-- V32 — Add database constraints for nonnegative money values
--
-- Authority: SKB v3 §34.4; MONEY_COLUMN_STANDARDS; DATABASE_CONSTRAINTS_STRATEGY.
--
-- Rule:
--   Money amounts default to non-negative: amount >= 0
--   Storage: NUMERIC(19, 4) (see MoneyConstants.PRECISION / SCALE)
--
-- Naming for table-level CHECKs (required on every money amount column unless
-- the domain is used as the column type):
--   ck_<table>_<column>_non_negative
--   e.g. ck_menu_item_prices_amount_non_negative
--        CHECK (amount >= 0)
--
-- Nullable money (rare): CHECK (amount IS NULL OR amount >= 0)
--
-- Signed exception (must be documented on the column): accounting journal lines,
-- ledger adjustments, and similar entries may allow negatives — use an explicit
-- signed column / omit non-negative CHECK only when the domain requires it.
--
-- Current schema: no money amount tables yet (menu/order/payment deferred).
-- This migration installs a reusable PostgreSQL domain so the constraint exists
-- as database truth before those tables are created, and documents the pattern.
-- =============================================================================

-- Reusable domain: nonnegative money amount (numeric(19,4), value >= 0)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'ikal_nonnegative_money'
          AND n.nspname = 'public'
    ) THEN
        EXECUTE $domain$
            CREATE DOMAIN ikal_nonnegative_money AS NUMERIC(19, 4)
                CONSTRAINT ck_ikal_nonnegative_money_value
                    CHECK (VALUE >= 0)
        $domain$;
    END IF;
END $$;

COMMENT ON DOMAIN ikal_nonnegative_money IS
    'SKB v3: Add database constraints for nonnegative money values. NUMERIC(19,4) with VALUE >= 0. Prefer column type ikal_nonnegative_money or table CHECK ck_<table>_<column>_non_negative. Signed money (journals) must not use this domain.';

-- Currency length companion (ISO 4217 length) — optional helper domain for future tables
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'ikal_currency_code'
          AND n.nspname = 'public'
    ) THEN
        EXECUTE $domain$
            CREATE DOMAIN ikal_currency_code AS VARCHAR(3)
                CONSTRAINT ck_ikal_currency_code_length
                    CHECK (char_length(VALUE) = 3)
        $domain$;
    END IF;
END $$;

COMMENT ON DOMAIN ikal_currency_code IS
    'SKB v3: ISO 4217 currency code (length 3). Pair with nonnegative money amounts; default operational currency is SAR.';
