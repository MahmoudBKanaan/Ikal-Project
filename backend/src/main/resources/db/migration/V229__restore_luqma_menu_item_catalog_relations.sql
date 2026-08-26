-- Restore the catalogue data that belonged to the original Luqma items before
-- V207 replaced those rows with the canonical public-menu item identifiers.
--
-- The original rows remain inactive for historical order/audit references. This
-- migration deliberately copies catalogue configuration instead of repointing
-- historical orders, ratings, or comments.

CREATE TEMPORARY TABLE luqma_menu_item_restore_map (
    source_id INTEGER PRIMARY KEY,
    old_menu_item_id UUID NOT NULL UNIQUE,
    new_menu_item_id UUID NOT NULL UNIQUE
) ON COMMIT DROP;

INSERT INTO luqma_menu_item_restore_map (source_id, old_menu_item_id, new_menu_item_id)
WITH old_luqma_items AS (
    SELECT
        item.id AS old_menu_item_id,
        substring(item.image_file_id FROM '([0-9]{2})\.webp$')::INTEGER AS source_id
    FROM menu_items AS item
    JOIN brands AS brand ON brand.id = item.brand_id
    WHERE brand.brand_code = 'LUQMA'
      AND item.status = 'INACTIVE'
      AND item.deleted_at IS NULL
      AND item.image_file_id ~ '^/catalog/luqma/images/[0-9]{2}\.webp$'
), canonical_keys AS (
    SELECT
        old_menu_item_id,
        source_id,
        CASE
            WHEN source_id BETWEEN 1 AND 16 THEN 'coffee'
            WHEN source_id BETWEEN 17 AND 22 THEN 'tea-saudi-coffee'
            WHEN source_id BETWEEN 23 AND 32 THEN 'meals-sandwiches'
            WHEN source_id BETWEEN 33 AND 37 THEN 'desserts'
            WHEN source_id BETWEEN 38 AND 44 THEN 'juices-cold'
            WHEN source_id BETWEEN 45 AND 52 THEN 'appetizers'
            WHEN source_id BETWEEN 53 AND 54 THEN 'stews'
            WHEN source_id BETWEEN 55 AND 57 THEN 'soup-rice'
            WHEN source_id BETWEEN 58 AND 65 THEN 'grilled'
            WHEN source_id BETWEEN 66 AND 73 THEN 'pasta-pizza'
        END AS category_key,
        CASE
            WHEN source_id BETWEEN 1 AND 16 THEN source_id
            WHEN source_id BETWEEN 17 AND 22 THEN source_id - 16
            WHEN source_id BETWEEN 23 AND 32 THEN source_id - 22
            WHEN source_id BETWEEN 33 AND 37 THEN source_id - 32
            WHEN source_id BETWEEN 38 AND 44 THEN source_id - 37
            WHEN source_id BETWEEN 45 AND 52 THEN source_id - 44
            WHEN source_id BETWEEN 53 AND 54 THEN source_id - 52
            WHEN source_id BETWEEN 55 AND 57 THEN source_id - 54
            WHEN source_id BETWEEN 58 AND 65 THEN source_id - 57
            WHEN source_id BETWEEN 66 AND 73 THEN source_id - 65
        END AS item_order
    FROM old_luqma_items
    WHERE source_id BETWEEN 1 AND 73
)
SELECT
    key.source_id,
    key.old_menu_item_id,
    item.id
FROM canonical_keys AS key
JOIN menu_items AS item
  ON item.id = md5(
      'public-item-20260822-LUQMA-' || key.category_key || '-' || key.item_order
  )::UUID
JOIN brands AS brand
  ON brand.id = item.brand_id
 AND brand.brand_code = 'LUQMA'
WHERE item.status = 'ACTIVE'
  AND item.deleted_at IS NULL;

DO $$
DECLARE
    legacy_count INTEGER;
    mapped_count INTEGER;
    mismatched_name_count INTEGER;
BEGIN
    SELECT count(*)
      INTO legacy_count
      FROM menu_items AS item
      JOIN brands AS brand ON brand.id = item.brand_id
     WHERE brand.brand_code = 'LUQMA'
       AND item.status = 'INACTIVE'
       AND item.deleted_at IS NULL
       AND item.image_file_id ~ '^/catalog/luqma/images/[0-9]{2}\.webp$';

    SELECT count(*) INTO mapped_count FROM luqma_menu_item_restore_map;

    IF legacy_count > 0 AND legacy_count <> 73 THEN
        RAISE EXCEPTION
            'Expected 73 legacy Luqma catalogue items when restoring V207 data, found %',
            legacy_count;
    END IF;

    IF mapped_count <> legacy_count THEN
        RAISE EXCEPTION
            'Mapped % of % legacy Luqma catalogue items', mapped_count, legacy_count;
    END IF;

    SELECT count(*)
      INTO mismatched_name_count
      FROM luqma_menu_item_restore_map AS map
      JOIN menu_items AS old_item ON old_item.id = map.old_menu_item_id
      JOIN menu_items AS new_item ON new_item.id = map.new_menu_item_id
     WHERE lower(btrim(old_item.display_name_en))
               <> lower(btrim(new_item.display_name_en))
       AND NOT (
           map.source_id = 31
           AND old_item.display_name_en = 'Seafood Sandw.'
           AND new_item.display_name_en = 'Seafood Sandwich'
       );

    IF mismatched_name_count <> 0 THEN
        RAISE EXCEPTION
            'Refusing to restore % Luqma item mappings with unexpected names',
            mismatched_name_count;
    END IF;
END $$;

-- Retain the new canonical descriptions, categories, preparation stations, and
-- routing keys. Restore the enrichment fields that V207 omitted.
UPDATE menu_items AS new_item
SET product_id = COALESCE(new_item.product_id, old_item.product_id),
    product_variant_id = COALESCE(new_item.product_variant_id, old_item.product_variant_id),
    image_file_id = COALESCE(new_item.image_file_id, old_item.image_file_id),
    calories_kcal = COALESCE(new_item.calories_kcal, old_item.calories_kcal),
    updated_at = now(),
    version = new_item.version + 1
FROM luqma_menu_item_restore_map AS map
JOIN menu_items AS old_item ON old_item.id = map.old_menu_item_id
WHERE new_item.id = map.new_menu_item_id;

INSERT INTO menu_item_prices (
    id, menu_item_id, outlet_id, sales_channel_id, price, currency,
    tax_included, valid_from, valid_to, status,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-price-' || price.id || '-' || map.new_menu_item_id)::UUID,
    map.new_menu_item_id, price.outlet_id, price.sales_channel_id, price.price, price.currency,
    price.tax_included, price.valid_from, price.valid_to, price.status,
    price.created_at, price.created_by, price.updated_at, price.updated_by,
    price.deleted_at, price.deleted_by, price.version
FROM menu_item_prices AS price
JOIN luqma_menu_item_restore_map AS map ON map.old_menu_item_id = price.menu_item_id
ON CONFLICT (id) DO NOTHING;

INSERT INTO branch_availabilities (
    id, menu_item_id, outlet_id, available,
    unavailable_reason_en, unavailable_reason_ar,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-availability-' || availability.id || '-' || map.new_menu_item_id)::UUID,
    map.new_menu_item_id, availability.outlet_id, availability.available,
    availability.unavailable_reason_en, availability.unavailable_reason_ar,
    availability.created_at, availability.created_by, availability.updated_at, availability.updated_by,
    availability.deleted_at, availability.deleted_by, availability.version
FROM branch_availabilities AS availability
JOIN luqma_menu_item_restore_map AS map ON map.old_menu_item_id = availability.menu_item_id
ON CONFLICT (menu_item_id, outlet_id) DO NOTHING;

INSERT INTO menu_item_modifier_groups (
    id, menu_item_id, modifier_group_id, sort_order,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-modifier-group-' || link.id || '-' || map.new_menu_item_id)::UUID,
    map.new_menu_item_id, link.modifier_group_id, link.sort_order,
    link.created_at, link.created_by, link.updated_at, link.updated_by,
    link.deleted_at, link.deleted_by, link.version
FROM menu_item_modifier_groups AS link
JOIN luqma_menu_item_restore_map AS map ON map.old_menu_item_id = link.menu_item_id
ON CONFLICT (menu_item_id, modifier_group_id) DO NOTHING;

INSERT INTO menu_item_specification_groups (
    id, menu_item_id, specification_group_id, sort_order,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-specification-group-' || link.id || '-' || map.new_menu_item_id)::UUID,
    map.new_menu_item_id, link.specification_group_id, link.sort_order,
    link.created_at, link.created_by, link.updated_at, link.updated_by,
    link.deleted_at, link.deleted_by, link.version
FROM menu_item_specification_groups AS link
JOIN luqma_menu_item_restore_map AS map ON map.old_menu_item_id = link.menu_item_id
ON CONFLICT (menu_item_id, specification_group_id) DO NOTHING;

INSERT INTO item_specifications (
    id, menu_item_id, name_en, name_ar, type, required,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-specification-' || specification.id || '-' || map.new_menu_item_id)::UUID,
    map.new_menu_item_id, specification.name_en, specification.name_ar,
    specification.type, specification.required,
    specification.created_at, specification.created_by,
    specification.updated_at, specification.updated_by,
    specification.deleted_at, specification.deleted_by, specification.version
FROM item_specifications AS specification
JOIN luqma_menu_item_restore_map AS map ON map.old_menu_item_id = specification.menu_item_id
ON CONFLICT (id) DO NOTHING;

INSERT INTO item_specification_options (
    id, specification_id, name_en, name_ar, price_delta, sort_order, default_option,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-specification-option-' || option.id || '-' || map.new_menu_item_id)::UUID,
    md5('luqma-v207-restored-specification-' || specification.id || '-' || map.new_menu_item_id)::UUID,
    option.name_en, option.name_ar, option.price_delta, option.sort_order, option.default_option,
    option.created_at, option.created_by, option.updated_at, option.updated_by,
    option.deleted_at, option.deleted_by, option.version
FROM item_specification_options AS option
JOIN item_specifications AS specification ON specification.id = option.specification_id
JOIN luqma_menu_item_restore_map AS map ON map.old_menu_item_id = specification.menu_item_id
ON CONFLICT (id) DO NOTHING;

INSERT INTO combo_groups (
    id, menu_item_id, name_en, name_ar, required,
    min_selections, max_selections, sort_order,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-combo-group-' || combo.id || '-' || map.new_menu_item_id)::UUID,
    map.new_menu_item_id, combo.name_en, combo.name_ar, combo.required,
    combo.min_selections, combo.max_selections, combo.sort_order,
    combo.created_at, combo.created_by, combo.updated_at, combo.updated_by,
    combo.deleted_at, combo.deleted_by, combo.version
FROM combo_groups AS combo
JOIN luqma_menu_item_restore_map AS map ON map.old_menu_item_id = combo.menu_item_id
ON CONFLICT (id) DO NOTHING;

INSERT INTO combo_choices (
    id, combo_group_id, component_menu_item_id, quantity,
    price_delta, sort_order, default_choice,
    created_at, created_by, updated_at, updated_by,
    deleted_at, deleted_by, version
)
SELECT
    md5('luqma-v207-restored-combo-choice-' || choice.id || '-' || owner_map.new_menu_item_id)::UUID,
    md5('luqma-v207-restored-combo-group-' || combo.id || '-' || owner_map.new_menu_item_id)::UUID,
    COALESCE(component_map.new_menu_item_id, choice.component_menu_item_id),
    choice.quantity, choice.price_delta, choice.sort_order, choice.default_choice,
    choice.created_at, choice.created_by, choice.updated_at, choice.updated_by,
    choice.deleted_at, choice.deleted_by, choice.version
FROM combo_choices AS choice
JOIN combo_groups AS combo ON combo.id = choice.combo_group_id
JOIN luqma_menu_item_restore_map AS owner_map ON owner_map.old_menu_item_id = combo.menu_item_id
LEFT JOIN luqma_menu_item_restore_map AS component_map
       ON component_map.old_menu_item_id = choice.component_menu_item_id
ON CONFLICT (id) DO NOTHING;

-- Offers are current catalogue content rather than historical transaction rows,
-- so point them at the canonical item instead of duplicating the offer itself.
UPDATE public_offers AS offer
SET menu_item_id = map.new_menu_item_id,
    updated_at = now(),
    version = offer.version + 1
FROM luqma_menu_item_restore_map AS map
WHERE offer.menu_item_id = map.old_menu_item_id;

