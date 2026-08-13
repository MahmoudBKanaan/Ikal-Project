ALTER TABLE menu_items
    ADD COLUMN calories_kcal INTEGER;

ALTER TABLE menu_items
    ADD CONSTRAINT ck_menu_items_calories_non_negative
        CHECK (calories_kcal IS NULL OR calories_kcal >= 0);
