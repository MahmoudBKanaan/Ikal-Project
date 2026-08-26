ALTER TABLE menu_categories
    ADD COLUMN IF NOT EXISTS icon_key VARCHAR(40) NOT NULL DEFAULT 'CATEGORY';

UPDATE menu_categories
SET icon_key = CASE
    WHEN lower(name_en) LIKE '%salad%' OR name_ar LIKE '%سلط%' THEN 'SALADS'
    WHEN lower(name_en) LIKE '%sandwich%' OR name_ar LIKE '%ساند%' THEN 'SANDWICHES'
    WHEN lower(name_en) LIKE '%drink%' OR name_ar LIKE '%مشروب%' THEN 'DRINKS'
    WHEN lower(name_en) LIKE '%meal%' OR name_ar LIKE '%وجب%' THEN 'MEALS'
    WHEN lower(name_en) LIKE '%dessert%' OR name_ar LIKE '%حلى%' OR name_ar LIKE '%حلويات%' THEN 'DESSERTS'
    ELSE 'CATEGORY'
END;

ALTER TABLE menu_categories
    DROP CONSTRAINT IF EXISTS ck_menu_categories_icon_key;

ALTER TABLE menu_categories
    ADD CONSTRAINT ck_menu_categories_icon_key CHECK (
        icon_key IN ('CATEGORY', 'SALADS', 'SANDWICHES', 'DRINKS', 'MEALS', 'DESSERTS')
    );
