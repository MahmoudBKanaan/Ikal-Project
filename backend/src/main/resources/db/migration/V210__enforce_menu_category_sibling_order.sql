ALTER TABLE menu_categories
    ADD CONSTRAINT uq_menu_categories_sibling_sort_order
    UNIQUE NULLS NOT DISTINCT (menu_id, parent_category_id, sort_order)
    DEFERRABLE INITIALLY DEFERRED;
