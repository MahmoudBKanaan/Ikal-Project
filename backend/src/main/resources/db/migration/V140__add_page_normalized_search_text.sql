-- SKB v3 section 8.6: Arabic public-content search uses a separate non-display key.
ALTER TABLE pages ADD COLUMN normalized_search_text TEXT;

UPDATE pages
SET normalized_search_text = ikal_normalize_arabic_search(
    title_ar || ' ' || title_en || ' ' || slug);

ALTER TABLE pages
    ALTER COLUMN normalized_search_text SET NOT NULL,
    ADD CONSTRAINT ck_pages_normalized_search_text_not_blank
        CHECK (btrim(normalized_search_text) <> '');

CREATE INDEX ix_pages_normalized_search_text
    ON pages (normalized_search_text)
    WHERE deleted_at IS NULL;

COMMENT ON COLUMN pages.normalized_search_text IS
    'SKB v3 section 8.6 search-only normalized Arabic/English page title and slug.';
