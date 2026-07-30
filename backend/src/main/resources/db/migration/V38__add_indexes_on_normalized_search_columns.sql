-- =============================================================================
-- V38 — Add indexes on normalized search columns
--
-- Authority: SKB v3 §8.6 Arabic Search; §34.7 indexes ("Arabic normalized search
-- indexes where search is needed"); DATABASE_INDEXES_STRATEGY.
--
-- Columns created in V37:
--   brands.normalized_search_text
--   app_users.normalized_search_text
--   app_users.normalized_phone_search_text
--
-- Index naming: ix_<table>_<column>
-- Partial WHERE ... IS NOT NULL keeps sparse phone/name keys lean.
-- Future tables (menu_items, content, job_posts, …) add matching ix_* when created.
-- =============================================================================

-- Brands (SKB: brand Arabic search)
CREATE INDEX IF NOT EXISTS ix_brands_normalized_search_text
    ON brands (normalized_search_text)
    WHERE normalized_search_text IS NOT NULL;

COMMENT ON INDEX ix_brands_normalized_search_text IS
    'SKB v3: Add indexes on normalized search columns (brands.normalized_search_text).';

-- App users — display name search (customers/employees foundation)
CREATE INDEX IF NOT EXISTS ix_app_users_normalized_search_text
    ON app_users (normalized_search_text)
    WHERE normalized_search_text IS NOT NULL;

COMMENT ON INDEX ix_app_users_normalized_search_text IS
    'SKB v3: Add indexes on normalized search columns (app_users.normalized_search_text).';

-- App users — phone search (orders by phone)
CREATE INDEX IF NOT EXISTS ix_app_users_normalized_phone_search_text
    ON app_users (normalized_phone_search_text)
    WHERE normalized_phone_search_text IS NOT NULL;

COMMENT ON INDEX ix_app_users_normalized_phone_search_text IS
    'SKB v3: Add indexes on normalized search columns (app_users.normalized_phone_search_text).';
