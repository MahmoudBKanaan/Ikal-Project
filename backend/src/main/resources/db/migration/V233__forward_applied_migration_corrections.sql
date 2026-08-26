-- Applied migrations are immutable. Carry the company rename and the later
-- audit/report additions forward from their original V222/V228/V231 forms.

UPDATE ikal_companies
SET code = 'IKAL', name_en = 'Ikal', name_ar = 'إيكال', updated_at = now()
WHERE id = '00000000-0000-0000-0000-000000000001';

-- V222 briefly tightened these optional ownership links. Restore the SKB
-- contract for databases where that migration was already applied.
ALTER TABLE brands ALTER COLUMN legal_entity_id DROP NOT NULL;
ALTER TABLE outlets ALTER COLUMN legal_entity_id DROP NOT NULL;

ALTER FUNCTION enforce_eka_operating_hierarchy()
    RENAME TO enforce_ikal_operating_hierarchy;

ALTER TRIGGER trg_brands_eka_hierarchy ON brands
    RENAME TO trg_brands_ikal_hierarchy;
ALTER TRIGGER trg_outlets_eka_hierarchy ON outlets
    RENAME TO trg_outlets_ikal_hierarchy;
ALTER TRIGGER trg_kitchens_eka_hierarchy ON kitchens
    RENAME TO trg_kitchens_ikal_hierarchy;

CREATE OR REPLACE FUNCTION enforce_ikal_operating_hierarchy() RETURNS trigger AS $$
DECLARE expected_company uuid; expected_brand uuid;
BEGIN
    IF TG_TABLE_NAME = 'brands' THEN
        SELECT ikal_company_id INTO expected_company FROM legal_entities WHERE id = NEW.legal_entity_id;
        IF NEW.legal_entity_id IS NOT NULL
           AND expected_company IS DISTINCT FROM NEW.ikal_company_id THEN
            RAISE EXCEPTION 'Brand legal entity must belong to the same Ikal company';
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
            RAISE EXCEPTION 'Outlet legal entity must belong to the same Ikal company';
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

ALTER TABLE audit_events
    ADD CONSTRAINT ck_audit_events_correlation_id_not_blank
        CHECK (correlation_id IS NULL OR btrim(correlation_id) <> '');

ALTER TABLE report_exports
    ADD COLUMN scope_type VARCHAR(40),
    ADD COLUMN scope_id UUID;

UPDATE report_exports
SET scope_type = 'IKAL_COMPANY', scope_id = ikal_company_id
WHERE scope_type IS NULL OR scope_id IS NULL;

ALTER TABLE report_exports
    ALTER COLUMN scope_type SET NOT NULL,
    ALTER COLUMN scope_id SET NOT NULL;

ALTER TABLE report_exports
    ADD CONSTRAINT ck_report_export_scope_type CHECK (scope_type IN (
        'IKAL_COMPANY', 'LEGAL_ENTITY', 'BRAND', 'OUTLET', 'KITCHEN'));
