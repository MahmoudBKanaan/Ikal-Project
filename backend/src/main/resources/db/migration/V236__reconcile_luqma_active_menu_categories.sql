-- Reconcile the canonical active Luqma menu with the five customer-facing
-- business categories retained by the historical development menu. V207
-- correctly seeded all 73 items, but split Drinks into three presentation
-- categories and Meals into four presentation categories. The Management SPA
-- must manage the same category model that customers see.

DO $$
DECLARE
    luqma_menu_id UUID := md5('public-menu-20260822-LUQMA')::UUID;
    reconciliation_actor UUID := md5('luqma-menu-category-reconciliation')::UUID;
    active_menu_count INTEGER;
    active_item_count INTEGER;
    active_category_count INTEGER;
    invalid_assignment_count INTEGER;
    category_counts JSONB;
BEGIN
    SELECT count(*)
      INTO active_menu_count
      FROM menus AS menu
      JOIN brands AS brand ON brand.id = menu.brand_id
     WHERE menu.id = luqma_menu_id
       AND brand.brand_code = 'LUQMA'
       AND menu.status = 'ACTIVE'
       AND menu.deleted_at IS NULL;

    IF active_menu_count <> 1 THEN
        RAISE EXCEPTION 'Expected exactly one canonical active Luqma menu, found %', active_menu_count;
    END IF;

    SELECT count(*)
      INTO active_item_count
      FROM menu_items
     WHERE menu_id = luqma_menu_id
       AND status = 'ACTIVE'
       AND deleted_at IS NULL;

    IF active_item_count <> 73 THEN
        RAISE EXCEPTION 'Expected 73 active Luqma menu items before category reconciliation, found %', active_item_count;
    END IF;

    -- Collapse the former Drinks subcategories into Drinks.
    UPDATE menu_items
       SET menu_category_id = md5('public-category-20260822-LUQMA-coffee')::UUID,
           updated_at = now(),
           version = version + 1
     WHERE menu_id = luqma_menu_id
       AND menu_category_id IN (
           md5('public-category-20260822-LUQMA-tea-saudi-coffee')::UUID,
           md5('public-category-20260822-LUQMA-juices-cold')::UUID
       );

    -- Collapse the former Meals subcategories into Meals.
    UPDATE menu_items
       SET menu_category_id = md5('public-category-20260822-LUQMA-stews')::UUID,
           updated_at = now(),
           version = version + 1
     WHERE menu_id = luqma_menu_id
       AND menu_category_id IN (
           md5('public-category-20260822-LUQMA-soup-rice')::UUID,
           md5('public-category-20260822-LUQMA-grilled')::UUID,
           md5('public-category-20260822-LUQMA-pasta-pizza')::UUID
       );

    -- Reuse stable canonical IDs while adopting the authoritative five names
    -- and ordering from the Luqma customer catalogue.
    UPDATE menu_categories AS category
       SET name_en = desired.name_en,
           name_ar = desired.name_ar,
           sort_order = desired.sort_order,
           parent_category_id = NULL,
           status = 'ACTIVE',
           deleted_at = NULL,
           deleted_by = NULL,
           updated_at = now(),
           version = category.version + 1
      FROM (VALUES
          (md5('public-category-20260822-LUQMA-coffee')::UUID, 'Drinks', 'مشروبات', 1),
          (md5('public-category-20260822-LUQMA-meals-sandwiches')::UUID, 'Sandwiches', 'ساندوتش', 23),
          (md5('public-category-20260822-LUQMA-desserts')::UUID, 'Desserts', 'الحلى', 33),
          (md5('public-category-20260822-LUQMA-appetizers')::UUID, 'Salads', 'سلطات', 45),
          (md5('public-category-20260822-LUQMA-stews')::UUID, 'Meals', 'وجبات', 53)
     ) AS desired(id, name_en, name_ar, sort_order)
     WHERE category.id = desired.id
       AND category.menu_id = luqma_menu_id
       AND ROW(
           category.name_en,
           category.name_ar,
           category.sort_order,
           category.parent_category_id,
           category.status,
           category.deleted_at,
           category.deleted_by
       ) IS DISTINCT FROM ROW(
           desired.name_en,
           desired.name_ar,
           desired.sort_order,
           NULL::UUID,
           'ACTIVE',
           NULL::TIMESTAMPTZ,
           NULL::UUID
       );

    -- Retain obsolete category rows for audit history, but exclude them from
    -- every current management and public projection.
    UPDATE menu_categories
       SET status = 'INACTIVE',
           deleted_at = COALESCE(deleted_at, now()),
           deleted_by = COALESCE(deleted_by, reconciliation_actor),
           updated_at = now(),
           version = version + 1
     WHERE menu_id = luqma_menu_id
       AND id IN (
           md5('public-category-20260822-LUQMA-tea-saudi-coffee')::UUID,
           md5('public-category-20260822-LUQMA-juices-cold')::UUID,
           md5('public-category-20260822-LUQMA-soup-rice')::UUID,
           md5('public-category-20260822-LUQMA-grilled')::UUID,
           md5('public-category-20260822-LUQMA-pasta-pizza')::UUID
       )
       AND (status <> 'INACTIVE' OR deleted_at IS NULL OR deleted_by IS NULL);

    SELECT count(*)
      INTO active_category_count
      FROM menu_categories
     WHERE menu_id = luqma_menu_id
       AND status = 'ACTIVE'
       AND deleted_at IS NULL;

    SELECT count(*)
      INTO invalid_assignment_count
      FROM menu_items AS item
      LEFT JOIN menu_categories AS category
        ON category.id = item.menu_category_id
       AND category.menu_id = item.menu_id
       AND category.status = 'ACTIVE'
       AND category.deleted_at IS NULL
     WHERE item.menu_id = luqma_menu_id
       AND item.status = 'ACTIVE'
       AND item.deleted_at IS NULL
       AND category.id IS NULL;

    SELECT jsonb_object_agg(counts.name_en, counts.item_count)
      INTO category_counts
      FROM (
          SELECT category.name_en, count(item.id) AS item_count
            FROM menu_categories AS category
            LEFT JOIN menu_items AS item
              ON item.menu_category_id = category.id
             AND item.status = 'ACTIVE'
             AND item.deleted_at IS NULL
           WHERE category.menu_id = luqma_menu_id
             AND category.status = 'ACTIVE'
             AND category.deleted_at IS NULL
           GROUP BY category.name_en
      ) AS counts;

    IF active_category_count <> 5 OR invalid_assignment_count <> 0 OR category_counts <>
       '{"Drinks": 29, "Sandwiches": 10, "Desserts": 5, "Salads": 8, "Meals": 21}'::JSONB THEN
        RAISE EXCEPTION
            'Invalid reconciled Luqma catalogue: categories=%, invalid assignments=%, distribution=%',
            active_category_count, invalid_assignment_count, category_counts;
    END IF;
END $$;
