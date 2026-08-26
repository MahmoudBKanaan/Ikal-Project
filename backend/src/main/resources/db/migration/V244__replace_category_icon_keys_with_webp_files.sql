ALTER TABLE menu_categories
    ADD COLUMN IF NOT EXISTS icon_file_id VARCHAR(255);

ALTER TABLE menu_categories
    DROP COLUMN IF EXISTS icon_key;
