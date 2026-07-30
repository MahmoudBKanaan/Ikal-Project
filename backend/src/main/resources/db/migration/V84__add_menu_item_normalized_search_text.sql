-- SKB v3 section 8.6: normalized Arabic search key for menu items.
ALTER TABLE menu_items
    ADD COLUMN normalized_search_text TEXT;

UPDATE menu_items
SET normalized_search_text = ikal_normalize_arabic_search(
    concat_ws(' ', display_name_ar, display_name_en, description_ar, description_en));

ALTER TABLE menu_items
    ALTER COLUMN normalized_search_text SET NOT NULL,
    ADD CONSTRAINT ck_menu_items_normalized_search_text_not_blank
        CHECK (btrim(normalized_search_text) <> '');

CREATE INDEX ix_menu_items_normalized_search_text
    ON menu_items (normalized_search_text);

COMMENT ON COLUMN menu_items.normalized_search_text IS
    'SKB v3 section 8.6 search-only normalized bilingual text; display fields remain unchanged.';
