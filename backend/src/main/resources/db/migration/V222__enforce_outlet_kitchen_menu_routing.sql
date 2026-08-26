-- EKA hierarchy and outlet-local, per-order-line kitchen routing.
UPDATE ikal_companies
SET code = 'EKA', name_en = 'EKA', name_ar = 'إيكا', updated_at = now()
WHERE id = '00000000-0000-0000-0000-000000000001';

-- The old legal-entity -> brand pointer is not part of the hierarchy.
UPDATE legal_entities SET brand_id = NULL WHERE brand_id IS NOT NULL;
ALTER TABLE legal_entities DROP CONSTRAINT IF EXISTS ck_legal_entities_brand_id_absent;
ALTER TABLE legal_entities ADD CONSTRAINT ck_legal_entities_brand_id_absent CHECK (brand_id IS NULL);

-- Brand and outlet legal-entity links remain optional. Routing requires the
-- company/brand/outlet hierarchy, not synthetic CR/VAT ownership data.

UPDATE orders o SET outlet_id = (
    SELECT outlet.id FROM outlets outlet WHERE outlet.brand_id = o.brand_id
      AND outlet.deleted_at IS NULL
    ORDER BY outlet.is_default DESC, outlet.created_at, outlet.id LIMIT 1
) WHERE o.outlet_id IS NULL;
DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM orders WHERE outlet_id IS NULL) THEN
        RAISE EXCEPTION 'Every order requires an outlet for routing, payment and accounting';
    END IF;
END $$;
ALTER TABLE orders ALTER COLUMN outlet_id SET NOT NULL;

UPDATE customer_invoices invoice SET outlet_id = orders.outlet_id
FROM orders WHERE orders.id = invoice.order_id AND invoice.outlet_id IS NULL;
ALTER TABLE customer_invoices ALTER COLUMN outlet_id SET NOT NULL;

ALTER TABLE kitchens ADD COLUMN routing_key VARCHAR(50);
UPDATE kitchens SET routing_key = 'GENERAL' WHERE routing_key IS NULL;
ALTER TABLE kitchens ALTER COLUMN routing_key SET NOT NULL;
ALTER TABLE kitchens ADD CONSTRAINT ck_kitchens_routing_key
    CHECK (routing_key ~ '^[A-Z0-9][A-Z0-9_]{0,49}$');
INSERT INTO kitchens(id, ikal_company_id, outlet_id, name_en, name_ar, routing_key,
                     kitchen_type, capacity_level, status, created_at, updated_at, version)
SELECT md5('general-kitchen-' || outlet.id::text)::uuid, outlet.ikal_company_id,
       outlet.id, brand.name_en || ' Kitchen', brand.name_ar || ' مطبخ',
       'GENERAL', 'BRAND_KITCHEN', NULL,
       'ACTIVE', now(), now(), 0
FROM outlets outlet JOIN brands brand ON brand.id = outlet.brand_id
WHERE outlet.deleted_at IS NULL
  AND NOT EXISTS (SELECT 1 FROM kitchens kitchen
                  WHERE kitchen.outlet_id = outlet.id AND kitchen.routing_key = 'GENERAL'
                    AND kitchen.deleted_at IS NULL);
CREATE UNIQUE INDEX uq_kitchens_outlet_routing_key_active
    ON kitchens(outlet_id, routing_key) WHERE deleted_at IS NULL;

ALTER TABLE menu_items ADD COLUMN kitchen_routing_key VARCHAR(50);
UPDATE menu_items SET kitchen_routing_key = 'GENERAL' WHERE kitchen_routing_key IS NULL;
ALTER TABLE menu_items ALTER COLUMN kitchen_routing_key SET NOT NULL;
ALTER TABLE menu_items ADD CONSTRAINT ck_menu_items_kitchen_routing_key
    CHECK (kitchen_routing_key ~ '^[A-Z0-9][A-Z0-9_]{0,49}$');
CREATE INDEX ix_menu_items_brand_kitchen_routing
    ON menu_items(brand_id, kitchen_routing_key) WHERE deleted_at IS NULL;

ALTER TABLE order_items ADD COLUMN kitchen_id UUID REFERENCES kitchens(id);
UPDATE order_items oi
SET kitchen_id = resolved.kitchen_id
FROM (
    SELECT oi2.id,
           COALESCE(
               CASE WHEN header_kitchen.outlet_id = o.outlet_id THEN o.kitchen_id END,
               routed.id
           ) AS kitchen_id
    FROM order_items oi2
    JOIN orders o ON o.id = oi2.order_id
    JOIN menu_items mi ON mi.id = oi2.menu_item_id
    LEFT JOIN kitchens header_kitchen ON header_kitchen.id = o.kitchen_id
    LEFT JOIN kitchens routed ON routed.ikal_company_id = o.ikal_company_id
        AND routed.outlet_id = o.outlet_id
        AND routed.routing_key = mi.kitchen_routing_key
        AND routed.status = 'ACTIVE' AND routed.deleted_at IS NULL
) resolved
WHERE resolved.id = oi.id;

DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM order_items WHERE kitchen_id IS NULL AND deleted_at IS NULL) THEN
        RAISE EXCEPTION 'Cannot enable per-line kitchen routing: existing order items are unresolved';
    END IF;
END $$;
ALTER TABLE order_items ADD CONSTRAINT ck_order_items_live_kitchen_required
    CHECK (deleted_at IS NOT NULL OR kitchen_id IS NOT NULL);
CREATE INDEX ix_order_items_kitchen_order ON order_items(kitchen_id, order_id)
    WHERE deleted_at IS NULL;

-- Header kitchen is retained only as a compatibility summary for single-kitchen orders.
UPDATE orders o SET kitchen_id = grouped.kitchen_id
FROM (
    SELECT order_id, CASE WHEN count(DISTINCT kitchen_id) = 1 THEN min(kitchen_id::text)::uuid END kitchen_id
    FROM order_items WHERE deleted_at IS NULL GROUP BY order_id
) grouped WHERE grouped.order_id = o.id AND o.kitchen_id IS DISTINCT FROM grouped.kitchen_id;

CREATE OR REPLACE FUNCTION enforce_eka_operating_hierarchy() RETURNS trigger AS $$
DECLARE expected_company uuid; expected_brand uuid;
BEGIN
    IF TG_TABLE_NAME = 'brands' THEN
        SELECT ikal_company_id INTO expected_company FROM legal_entities WHERE id = NEW.legal_entity_id;
        IF NEW.legal_entity_id IS NOT NULL
           AND expected_company IS DISTINCT FROM NEW.ikal_company_id THEN
            RAISE EXCEPTION 'Brand legal entity must belong to the same EKA company';
        END IF;
    ELSIF TG_TABLE_NAME = 'outlets' THEN
        SELECT ikal_company_id INTO expected_company FROM brands WHERE id = NEW.brand_id;
        IF expected_company IS DISTINCT FROM NEW.ikal_company_id THEN
            RAISE EXCEPTION 'Outlet must inherit its company from its one brand';
        END IF;
        IF NEW.legal_entity_id IS NOT NULL AND NOT EXISTS (
            SELECT 1 FROM legal_entities entity
            WHERE entity.id = NEW.legal_entity_id
              AND entity.ikal_company_id = NEW.ikal_company_id
        ) THEN
            RAISE EXCEPTION 'Outlet legal entity must belong to the same EKA company';
        END IF;
    ELSIF TG_TABLE_NAME = 'kitchens' THEN
        SELECT ikal_company_id INTO expected_company FROM outlets WHERE id = NEW.outlet_id;
        IF expected_company IS DISTINCT FROM NEW.ikal_company_id THEN
            RAISE EXCEPTION 'Kitchen must inherit its company from its one outlet';
        END IF;
    ELSIF TG_TABLE_NAME = 'order_items' THEN
        SELECT o.outlet_id, o.brand_id INTO expected_company, expected_brand
        FROM orders o WHERE o.id = NEW.order_id;
        IF NOT EXISTS (
            SELECT 1 FROM kitchens k JOIN menu_items mi ON mi.id = NEW.menu_item_id
            WHERE k.id = NEW.kitchen_id AND k.outlet_id = expected_company
              AND mi.brand_id = expected_brand AND k.routing_key = mi.kitchen_routing_key
              AND k.status = 'ACTIVE' AND k.deleted_at IS NULL
        ) THEN
            RAISE EXCEPTION 'Order item kitchen must match its menu routing role inside the order outlet';
        END IF;
    END IF;
    RETURN NEW;
END; $$ LANGUAGE plpgsql;

CREATE TRIGGER trg_brands_eka_hierarchy BEFORE INSERT OR UPDATE OF ikal_company_id, legal_entity_id ON brands
FOR EACH ROW EXECUTE FUNCTION enforce_eka_operating_hierarchy();
CREATE TRIGGER trg_outlets_eka_hierarchy BEFORE INSERT OR UPDATE OF ikal_company_id, legal_entity_id, brand_id ON outlets
FOR EACH ROW EXECUTE FUNCTION enforce_eka_operating_hierarchy();
CREATE TRIGGER trg_kitchens_eka_hierarchy BEFORE INSERT OR UPDATE OF ikal_company_id, outlet_id ON kitchens
FOR EACH ROW EXECUTE FUNCTION enforce_eka_operating_hierarchy();
CREATE TRIGGER trg_order_items_kitchen_routing BEFORE INSERT OR UPDATE OF order_id, menu_item_id, kitchen_id ON order_items
FOR EACH ROW EXECUTE FUNCTION enforce_eka_operating_hierarchy();

-- Retain the legacy table only so older binaries fail closed during rolling local upgrades.
-- It cannot contain or accept a direct brand-to-kitchen association and has no API.
DELETE FROM brand_kitchens;
ALTER TABLE brand_kitchens ADD CONSTRAINT ck_brand_kitchens_direct_links_forbidden CHECK (false);
COMMENT ON TABLE brand_kitchens IS 'INERT LEGACY SHELL: direct brand-to-kitchen links are forbidden; route through outlets.';

COMMENT ON COLUMN kitchens.routing_key IS 'Stable outlet-local kitchen role, e.g. CAFE, MEALS, SANDWICH.';
COMMENT ON COLUMN menu_items.kitchen_routing_key IS 'Brand menu routing role; never a physical kitchen UUID.';
COMMENT ON COLUMN order_items.kitchen_id IS 'Immutable physical outlet kitchen resolved from the item routing role at order creation.';
