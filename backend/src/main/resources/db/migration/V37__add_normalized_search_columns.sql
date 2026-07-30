-- =============================================================================
-- V37 — Add normalized search columns where SKB v3 requires Arabic search
--
-- Authority: SKB v3 §8.6 Arabic Search; §34 indexes (columns now; indexes in V38+).
--
-- Rule:
--   * Store original text exactly as entered (name_en / name_ar / display_name / phone).
--   * Store normalized_search_text separately for search only (never for display).
--   * Normalize Arabic variants (alef family, teh marbuta, alef maqsura, tatweel,
--     diacritics) and optional digit mapping for phone/order search.
--
-- SKB search domains (existing tables today):
--   * Brands        → brands.normalized_search_text
--   * Customers / employees foundation + name search → app_users.normalized_search_text
--   * Orders by phone → app_users.normalized_phone_search_text
--
-- Deferred tables (add same column when created):
--   menu_items, content pages/blocks, job_posts, customers (if split), employees,
--   orders (customer name snapshot), complaints
--
-- App authority: com.ikal.ops.common.search.ArabicSearchNormalizer
-- SQL function below is a best-effort backfill aligned to the same rules.
-- Indexes on these columns: V38__add_indexes_on_normalized_search_columns.sql.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Best-effort SQL normalizer (mirrors ArabicSearchNormalizer core rules)
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION ikal_normalize_arabic_search(input text)
RETURNS text
LANGUAGE plpgsql
IMMUTABLE
AS $$
DECLARE
    result text;
BEGIN
    IF input IS NULL THEN
        RETURN NULL;
    END IF;

    result := input;

    -- Remove tatweel
    result := replace(result, E'\u0640', '');

    -- Remove common tashkeel / diacritics (064B–065F) and superscript alef
    result := regexp_replace(result, E'[\u064B-\u065F\u0670]', '', 'g');

    -- Alef variants → bare alef
    result := translate(
        result,
        E'\u0622\u0623\u0625\u0671\u0672\u0673\u0675',
        E'\u0627\u0627\u0627\u0627\u0627\u0627\u0627'
    );

    -- Alef maqsura → yeh
    result := replace(result, E'\u0649', E'\u064A');

    -- Teh marbuta → heh
    result := replace(result, E'\u0629', E'\u0647');

    -- Collapse whitespace
    result := lower(result);
    result := regexp_replace(btrim(result), '\s+', ' ', 'g');

    RETURN result;
END;
$$;

COMMENT ON FUNCTION ikal_normalize_arabic_search(text) IS
    'SKB v3 §8.6: best-effort Arabic search normalization for backfill; app uses ArabicSearchNormalizer.';

CREATE OR REPLACE FUNCTION ikal_normalize_phone_search(input text)
RETURNS text
LANGUAGE plpgsql
IMMUTABLE
AS $$
DECLARE
    result text;
BEGIN
    IF input IS NULL THEN
        RETURN NULL;
    END IF;

    result := ikal_normalize_arabic_search(input);

    -- Arabic-Indic digits ٠-٩ → 0-9
    result := translate(
        result,
        E'\u0660\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669',
        '0123456789'
    );
    -- Extended Arabic-Indic ۰-۹ → 0-9
    result := translate(
        result,
        E'\u06F0\u06F1\u06F2\u06F3\u06F4\u06F5\u06F6\u06F7\u06F8\u06F9',
        '0123456789'
    );

    RETURN result;
END;
$$;

COMMENT ON FUNCTION ikal_normalize_phone_search(text) IS
    'SKB v3 §8.6: phone/order search normalization (Arabic-Indic → Western digits).';

-- -----------------------------------------------------------------------------
-- brands (SKB: Brands)
-- -----------------------------------------------------------------------------
ALTER TABLE brands
    ADD COLUMN IF NOT EXISTS normalized_search_text TEXT;

COMMENT ON COLUMN brands.normalized_search_text IS
    'SKB v3: Add normalized search columns where SKB v3 requires Arabic search (brands). Search only; original names unchanged.';

UPDATE brands
SET normalized_search_text = ikal_normalize_arabic_search(
        btrim(coalesce(name_ar, '') || ' ' || coalesce(name_en, ''))
    )
WHERE normalized_search_text IS NULL
   OR btrim(normalized_search_text) = '';

-- -----------------------------------------------------------------------------
-- app_users (SKB: customers/employees name + phone search foundation)
-- -----------------------------------------------------------------------------
ALTER TABLE app_users
    ADD COLUMN IF NOT EXISTS normalized_search_text TEXT,
    ADD COLUMN IF NOT EXISTS normalized_phone_search_text TEXT;

COMMENT ON COLUMN app_users.normalized_search_text IS
    'SKB v3: normalized display_name search key (Arabic search for people/customers/employees foundation).';
COMMENT ON COLUMN app_users.normalized_phone_search_text IS
    'SKB v3: normalized phone search key (orders by phone; Western digits).';

UPDATE app_users
SET normalized_search_text = ikal_normalize_arabic_search(display_name)
WHERE display_name IS NOT NULL
  AND (normalized_search_text IS NULL OR btrim(normalized_search_text) = '');

UPDATE app_users
SET normalized_phone_search_text = ikal_normalize_phone_search(phone)
WHERE phone IS NOT NULL
  AND btrim(phone) <> ''
  AND (normalized_phone_search_text IS NULL OR btrim(normalized_phone_search_text) = '');
