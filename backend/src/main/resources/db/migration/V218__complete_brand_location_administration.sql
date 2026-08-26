ALTER TABLE outlet_service_areas
    ADD COLUMN delivery_fee NUMERIC(19, 2) NOT NULL DEFAULT 0,
    ADD COLUMN minimum_order_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_outlet_service_areas_delivery_fee_non_negative CHECK (delivery_fee >= 0),
    ADD CONSTRAINT ck_outlet_service_areas_minimum_order_non_negative CHECK (minimum_order_amount >= 0);

ALTER TABLE outlets
    ADD COLUMN city_id UUID REFERENCES saudi_cities(id),
    ADD COLUMN neighborhood_id UUID REFERENCES saudi_neighborhoods(id),
    ADD CONSTRAINT fk_outlets_neighborhood_city
        FOREIGN KEY (neighborhood_id, city_id) REFERENCES saudi_neighborhoods(id, city_id);

ALTER TABLE legal_entities
    ADD COLUMN city_id UUID REFERENCES saudi_cities(id),
    ADD COLUMN neighborhood_id UUID REFERENCES saudi_neighborhoods(id),
    ADD CONSTRAINT fk_legal_entities_neighborhood_city
        FOREIGN KEY (neighborhood_id, city_id) REFERENCES saudi_neighborhoods(id, city_id);

ALTER TABLE brand_kitchens
    ADD COLUMN priority INTEGER NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_brand_kitchens_priority_non_negative CHECK (priority >= 0);

CREATE INDEX ix_brand_kitchens_active_priority
    ON brand_kitchens (brand_id, priority, kitchen_id)
    WHERE deleted_at IS NULL AND status = 'ACTIVE';
