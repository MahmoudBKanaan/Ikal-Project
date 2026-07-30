-- SKB v3 section 8.6: Arabic complaint search uses a separate non-display key.
ALTER TABLE complaints ADD COLUMN normalized_search_text TEXT;

UPDATE complaints
SET normalized_search_text = ikal_normalize_arabic_search(subject || ' ' || description);

ALTER TABLE complaints
    ALTER COLUMN normalized_search_text SET NOT NULL,
    ADD CONSTRAINT ck_complaints_normalized_search_text_not_blank
        CHECK (btrim(normalized_search_text) <> '');

CREATE INDEX ix_complaints_normalized_search_text
    ON complaints (normalized_search_text)
    WHERE deleted_at IS NULL;

COMMENT ON COLUMN complaints.normalized_search_text IS
    'SKB v3 section 8.6 search-only normalized complaint subject and description.';
