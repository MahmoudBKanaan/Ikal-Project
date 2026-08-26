-- Each available menu item is routed to one explicit active kitchen in that outlet.
ALTER TABLE branch_availabilities ADD COLUMN kitchen_id UUID;

UPDATE branch_availabilities availability
SET kitchen_id = kitchen.id
FROM menu_items item
JOIN kitchens kitchen
  ON kitchen.ikal_company_id = item.ikal_company_id
 AND kitchen.routing_key = item.kitchen_routing_key
 AND kitchen.status = 'ACTIVE'
 AND kitchen.deleted_at IS NULL
WHERE item.id = availability.menu_item_id
  AND kitchen.outlet_id = availability.outlet_id
  AND availability.available
  AND availability.deleted_at IS NULL;

-- Legacy data may predate routing-key parity. Preserve availability by choosing the
-- outlet's first active kitchen; management can then select a different one explicitly.
UPDATE branch_availabilities availability
SET kitchen_id = (
    SELECT kitchen.id
    FROM kitchens kitchen
    WHERE kitchen.outlet_id = availability.outlet_id
      AND kitchen.status = 'ACTIVE'
      AND kitchen.deleted_at IS NULL
    ORDER BY kitchen.name_en, kitchen.id
    LIMIT 1
)
WHERE availability.available
  AND availability.kitchen_id IS NULL
  AND availability.deleted_at IS NULL;

-- An item cannot remain orderable at an outlet that has no active kitchen.
UPDATE branch_availabilities
SET available = FALSE,
    unavailable_reason_en = 'No active kitchen assigned',
    unavailable_reason_ar = 'لا يوجد مطبخ نشط مخصص'
WHERE available
  AND kitchen_id IS NULL
  AND deleted_at IS NULL;

DO $$ BEGIN
    IF EXISTS (
        SELECT 1 FROM branch_availabilities
        WHERE available AND kitchen_id IS NULL AND deleted_at IS NULL
    ) THEN
        RAISE EXCEPTION 'Cannot assign outlet kitchens: an available menu item has no active routed kitchen';
    END IF;
END $$;

ALTER TABLE branch_availabilities
    ADD CONSTRAINT fk_branch_availabilities_kitchen
        FOREIGN KEY (kitchen_id) REFERENCES kitchens(id),
    ADD CONSTRAINT ck_branch_availabilities_kitchen_state
        CHECK ((available AND kitchen_id IS NOT NULL)
            OR (NOT available AND kitchen_id IS NULL));

CREATE INDEX ix_branch_availabilities_kitchen_id
    ON branch_availabilities(kitchen_id) WHERE kitchen_id IS NOT NULL;

COMMENT ON COLUMN branch_availabilities.kitchen_id IS
    'Physical kitchen selected for this menu item in this outlet; required while available.';

-- Order lines must use the physical kitchen selected by the item's outlet availability.
CREATE OR REPLACE FUNCTION enforce_eka_operating_hierarchy() RETURNS trigger AS $$
DECLARE expected_company uuid; expected_legal_entity uuid; expected_brand uuid;
BEGIN
    IF TG_TABLE_NAME = 'brands' THEN
        SELECT ikal_company_id INTO expected_company FROM legal_entities WHERE id = NEW.legal_entity_id;
        IF expected_company IS DISTINCT FROM NEW.ikal_company_id THEN
            RAISE EXCEPTION 'Brand legal entity must belong to the same EKA company';
        END IF;
    ELSIF TG_TABLE_NAME = 'outlets' THEN
        SELECT ikal_company_id, legal_entity_id INTO expected_company, expected_legal_entity
        FROM brands WHERE id = NEW.brand_id;
        IF expected_company IS DISTINCT FROM NEW.ikal_company_id
           OR expected_legal_entity IS DISTINCT FROM NEW.legal_entity_id THEN
            RAISE EXCEPTION 'Outlet must inherit its company and legal entity from its one brand';
        END IF;
    ELSIF TG_TABLE_NAME = 'kitchens' THEN
        SELECT ikal_company_id INTO expected_company FROM outlets WHERE id = NEW.outlet_id;
        IF expected_company IS DISTINCT FROM NEW.ikal_company_id THEN
            RAISE EXCEPTION 'Kitchen must inherit its company from its one outlet';
        END IF;
    ELSIF TG_TABLE_NAME = 'branch_availabilities' THEN
        IF NEW.available AND NOT EXISTS (
            SELECT 1
            FROM menu_items item
            JOIN outlets outlet ON outlet.id = NEW.outlet_id
            JOIN kitchens kitchen ON kitchen.id = NEW.kitchen_id
            WHERE item.id = NEW.menu_item_id
              AND item.ikal_company_id = outlet.ikal_company_id
              AND item.brand_id = outlet.brand_id
              AND kitchen.ikal_company_id = outlet.ikal_company_id
              AND kitchen.outlet_id = outlet.id
              AND kitchen.status = 'ACTIVE'
              AND kitchen.deleted_at IS NULL
        ) THEN
            RAISE EXCEPTION 'Menu item availability kitchen must be active inside its outlet';
        END IF;
    ELSIF TG_TABLE_NAME = 'order_items' THEN
        SELECT o.outlet_id, o.brand_id INTO expected_company, expected_brand
        FROM orders o WHERE o.id = NEW.order_id;
        IF NOT EXISTS (
            SELECT 1
            FROM branch_availabilities availability
            JOIN menu_items item ON item.id = availability.menu_item_id
            JOIN kitchens kitchen ON kitchen.id = availability.kitchen_id
            WHERE availability.menu_item_id = NEW.menu_item_id
              AND availability.outlet_id = expected_company
              AND availability.available
              AND availability.deleted_at IS NULL
              AND item.brand_id = expected_brand
              AND kitchen.id = NEW.kitchen_id
              AND kitchen.outlet_id = expected_company
              AND kitchen.status = 'ACTIVE'
              AND kitchen.deleted_at IS NULL
        ) THEN
            RAISE EXCEPTION 'Order item kitchen must match its menu availability inside the order outlet';
        END IF;
    END IF;
    RETURN NEW;
END; $$ LANGUAGE plpgsql;

CREATE TRIGGER trg_branch_availabilities_kitchen
BEFORE INSERT OR UPDATE OF menu_item_id, outlet_id, kitchen_id, available
ON branch_availabilities
FOR EACH ROW EXECUTE FUNCTION enforce_eka_operating_hierarchy();
