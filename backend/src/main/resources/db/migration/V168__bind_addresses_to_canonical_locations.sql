-- Bind customer addresses, order snapshots, and outlet service areas to canonical locations.
-- Legacy city/district text columns are retained. Unresolved rows stay visible but are not
-- deliverable until a customer corrects them by selecting official IDs.

ALTER TABLE customer_addresses
    ADD COLUMN city_id UUID REFERENCES saudi_cities(id),
    ADD COLUMN neighborhood_id UUID REFERENCES saudi_neighborhoods(id),
    ADD COLUMN location_resolution_status VARCHAR(20) NOT NULL DEFAULT 'UNRESOLVED',
    ADD CONSTRAINT ck_customer_addresses_location_status_valid
        CHECK (location_resolution_status IN ('RESOLVED', 'UNRESOLVED', 'AMBIGUOUS')),
    ADD CONSTRAINT ck_customer_addresses_resolved_requires_ids
        CHECK (
            location_resolution_status <> 'RESOLVED'
            OR (city_id IS NOT NULL AND neighborhood_id IS NOT NULL)
        ),
    ADD CONSTRAINT ck_customer_addresses_unresolved_without_ids
        CHECK (
            location_resolution_status = 'RESOLVED'
            OR (city_id IS NULL AND neighborhood_id IS NULL)
        ),
    ADD CONSTRAINT fk_customer_addresses_canonical_pair
        FOREIGN KEY (neighborhood_id, city_id)
        REFERENCES saudi_neighborhoods (id, city_id);

CREATE INDEX ix_customer_addresses_city_id
    ON customer_addresses (city_id) WHERE deleted_at IS NULL AND city_id IS NOT NULL;
CREATE INDEX ix_customer_addresses_neighborhood_id
    ON customer_addresses (neighborhood_id)
    WHERE deleted_at IS NULL AND neighborhood_id IS NOT NULL;
CREATE INDEX ix_customer_addresses_location_status
    ON customer_addresses (location_resolution_status) WHERE deleted_at IS NULL;

ALTER TABLE orders
    ADD COLUMN delivery_city_id UUID REFERENCES saudi_cities(id),
    ADD COLUMN delivery_neighborhood_id UUID REFERENCES saudi_neighborhoods(id),
    ADD COLUMN delivery_city_name_ar VARCHAR(200),
    ADD COLUMN delivery_district_name_ar VARCHAR(200);

ALTER TABLE outlet_service_areas
    ADD COLUMN city_id UUID REFERENCES saudi_cities(id),
    ADD COLUMN neighborhood_id UUID REFERENCES saudi_neighborhoods(id);

CREATE INDEX ix_outlet_service_areas_city_id
    ON outlet_service_areas (city_id) WHERE deleted_at IS NULL AND city_id IS NOT NULL;
CREATE INDEX ix_outlet_service_areas_neighborhood_id
    ON outlet_service_areas (neighborhood_id)
    WHERE deleted_at IS NULL AND neighborhood_id IS NOT NULL;

CREATE TABLE location_legacy_address_migration (
    address_id UUID PRIMARY KEY REFERENCES customer_addresses(id),
    customer_id UUID NOT NULL,
    legacy_city VARCHAR(120) NOT NULL,
    legacy_district VARCHAR(120) NOT NULL,
    resolution_status VARCHAR(20) NOT NULL,
    matched_city_id UUID REFERENCES saudi_cities(id),
    matched_neighborhood_id UUID REFERENCES saudi_neighborhoods(id),
    migrated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO location_legacy_address_migration (
    address_id, customer_id, legacy_city, legacy_district, resolution_status
)
SELECT id, customer_id, city, district, 'UNRESOLVED'
FROM customer_addresses;

CREATE OR REPLACE FUNCTION saudi_location_match_key(value TEXT)
RETURNS TEXT
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT NULLIF(
        lower(
            btrim(
                regexp_replace(
                    regexp_replace(COALESCE(value, ''), '^\s*حي\s+', '', 'i'),
                    '\s+dist\.?\s*$',
                    '',
                    'i'
                )
            )
        ),
        ''
    );
$$;

WITH city_matches AS (
    SELECT
        address.id AS address_id,
        city.id AS city_id,
        COUNT(*) OVER (PARTITION BY address.id) AS match_count
    FROM customer_addresses address
    JOIN saudi_cities city
      ON city.deleted_at IS NULL
     AND (
            btrim(address.city) = city.name_ar
         OR lower(btrim(address.city)) = lower(city.name_en)
         OR saudi_location_match_key(address.city) = saudi_location_match_key(city.name_ar)
         OR saudi_location_match_key(address.city) = saudi_location_match_key(city.name_en)
     )
)
UPDATE customer_addresses address
SET location_resolution_status = 'AMBIGUOUS'
FROM city_matches match
WHERE address.id = match.address_id
  AND match.match_count > 1;

WITH unique_city AS (
    SELECT
        address.id AS address_id,
        (array_agg(city.id ORDER BY city.official_code))[1] AS city_id
    FROM customer_addresses address
    JOIN saudi_cities city
      ON city.deleted_at IS NULL
     AND (
            btrim(address.city) = city.name_ar
         OR lower(btrim(address.city)) = lower(city.name_en)
         OR saudi_location_match_key(address.city) = saudi_location_match_key(city.name_ar)
         OR saudi_location_match_key(address.city) = saudi_location_match_key(city.name_en)
     )
    WHERE address.location_resolution_status = 'UNRESOLVED'
    GROUP BY address.id
    HAVING COUNT(*) = 1
),
neighborhood_matches AS (
    SELECT
        city_match.address_id,
        city_match.city_id,
        neighborhood.id AS neighborhood_id,
        COUNT(*) OVER (PARTITION BY city_match.address_id) AS match_count
    FROM unique_city city_match
    JOIN customer_addresses address ON address.id = city_match.address_id
    JOIN saudi_neighborhoods neighborhood
      ON neighborhood.city_id = city_match.city_id
     AND neighborhood.deleted_at IS NULL
     AND (
            btrim(address.district) = neighborhood.name_ar
         OR lower(btrim(address.district)) = lower(neighborhood.name_en)
         OR saudi_location_match_key(address.district)
            = saudi_location_match_key(neighborhood.name_ar)
         OR saudi_location_match_key(address.district)
            = saudi_location_match_key(neighborhood.name_en)
     )
)
UPDATE customer_addresses address
SET
    city_id = CASE WHEN match.match_count = 1 THEN match.city_id ELSE NULL END,
    neighborhood_id = CASE WHEN match.match_count = 1 THEN match.neighborhood_id ELSE NULL END,
    location_resolution_status = CASE WHEN match.match_count = 1 THEN 'RESOLVED' ELSE 'AMBIGUOUS' END,
    city = CASE
        WHEN match.match_count = 1 THEN city.name_en
        ELSE address.city
    END,
    district = CASE
        WHEN match.match_count = 1 THEN neighborhood.name_en
        ELSE address.district
    END
FROM neighborhood_matches match
JOIN saudi_cities city ON city.id = match.city_id
JOIN saudi_neighborhoods neighborhood ON neighborhood.id = match.neighborhood_id
WHERE address.id = match.address_id;

UPDATE orders order_row
SET
    delivery_city_id = address.city_id,
    delivery_neighborhood_id = address.neighborhood_id,
    delivery_city_name_ar = city.name_ar,
    delivery_district_name_ar = neighborhood.name_ar
FROM customer_addresses address
LEFT JOIN saudi_cities city ON city.id = address.city_id
LEFT JOIN saudi_neighborhoods neighborhood ON neighborhood.id = address.neighborhood_id
WHERE order_row.delivery_address_id = address.id
  AND address.location_resolution_status = 'RESOLVED';

WITH service_city AS (
    SELECT
        area.id AS area_id,
        city.id AS city_id,
        COUNT(*) OVER (PARTITION BY area.id) AS match_count
    FROM outlet_service_areas area
    JOIN saudi_cities city
      ON city.deleted_at IS NULL
     AND area.city IS NOT NULL
     AND (
            btrim(area.city) = city.name_ar
         OR lower(btrim(area.city)) = lower(city.name_en)
         OR saudi_location_match_key(area.city) = saudi_location_match_key(city.name_ar)
         OR saudi_location_match_key(area.city) = saudi_location_match_key(city.name_en)
     )
)
UPDATE outlet_service_areas area
SET city_id = match.city_id
FROM service_city match
WHERE area.id = match.area_id
  AND match.match_count = 1;

UPDATE location_legacy_address_migration report
SET
    resolution_status = address.location_resolution_status,
    matched_city_id = address.city_id,
    matched_neighborhood_id = address.neighborhood_id
FROM customer_addresses address
WHERE report.address_id = address.id;

INSERT INTO outlet_service_areas (
    outlet_id, name_en, name_ar, city, city_id, area_type,
    pickup_enabled, delivery_enabled, status
)
SELECT
    outlet.id,
    'Abha city delivery',
    'توصيل مدينة أبها',
    'Abha',
    'fce3fb95-1015-5b17-be7a-5c989d0ad603',
    'CITY',
    TRUE,
    TRUE,
    'ACTIVE'
FROM outlets outlet
JOIN brands brand ON brand.id = outlet.brand_id
WHERE outlet.deleted_at IS NULL
  AND brand.deleted_at IS NULL
  AND brand.brand_code IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL')
  AND NOT EXISTS (
        SELECT 1
        FROM outlet_service_areas existing
        WHERE existing.outlet_id = outlet.id
          AND existing.deleted_at IS NULL
          AND existing.delivery_enabled = TRUE
          AND existing.status = 'ACTIVE'
  );

COMMENT ON TABLE location_legacy_address_migration IS
    'Auditable result of matching pre-catalogue city/district strings. Unresolved and ambiguous rows were not assigned guessed IDs.';
