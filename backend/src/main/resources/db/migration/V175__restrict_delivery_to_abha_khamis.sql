-- Delivery policy for the Abha-Khamis Mushayt urban area.
--
-- The Saudi location catalogue models the connected urban area through its two
-- canonical cities (Abha and Khamis Mushayt), not through a third synthetic city.
-- Keep those two canonical CITY areas enabled for every outlet and prevent any
-- previously configured area outside the approved cities from accepting delivery.

-- Preserve pickup configuration while removing delivery permission from every
-- service area that is not explicitly scoped to one of the approved city IDs.
UPDATE outlet_service_areas
SET
    delivery_enabled = FALSE,
    updated_at = now(),
    version = version + 1
WHERE deleted_at IS NULL
  AND delivery_enabled = TRUE
  AND (
      city_id IS NULL
      OR city_id NOT IN (
          'fce3fb95-1015-5b17-be7a-5c989d0ad603'::uuid, -- Abha
          '80cac1c7-b541-5725-be2f-89502fa0a937'::uuid  -- Khamis Mushayt
      )
  );

-- Ensure whole-city delivery for Abha. The NOT EXISTS predicate makes this safe
-- for outlets that already received the Abha area in V168.
INSERT INTO outlet_service_areas (
    outlet_id, name_en, name_ar, city, city_id, area_type,
    pickup_enabled, delivery_enabled, status
)
SELECT
    outlet.id,
    'Abha city delivery',
    'توصيل مدينة أبها',
    'Abha',
    'fce3fb95-1015-5b17-be7a-5c989d0ad603'::uuid,
    'CITY',
    TRUE,
    TRUE,
    'ACTIVE'
FROM outlets outlet
WHERE outlet.deleted_at IS NULL
  AND NOT EXISTS (
      SELECT 1
      FROM outlet_service_areas existing
      WHERE existing.outlet_id = outlet.id
        AND existing.deleted_at IS NULL
        AND existing.status = 'ACTIVE'
        AND existing.delivery_enabled = TRUE
        AND existing.area_type = 'CITY'
        AND existing.city_id = 'fce3fb95-1015-5b17-be7a-5c989d0ad603'::uuid
  );

-- Ensure whole-city delivery for Khamis Mushayt. Together with Abha this is the
-- configured Abha-Khamis Mushayt urban delivery region.
INSERT INTO outlet_service_areas (
    outlet_id, name_en, name_ar, city, city_id, area_type,
    pickup_enabled, delivery_enabled, status
)
SELECT
    outlet.id,
    'Khamis Mushayt city delivery',
    'توصيل مدينة خميس مشيط',
    'Khamis Mushayt',
    '80cac1c7-b541-5725-be2f-89502fa0a937'::uuid,
    'CITY',
    TRUE,
    TRUE,
    'ACTIVE'
FROM outlets outlet
WHERE outlet.deleted_at IS NULL
  AND NOT EXISTS (
      SELECT 1
      FROM outlet_service_areas existing
      WHERE existing.outlet_id = outlet.id
        AND existing.deleted_at IS NULL
        AND existing.status = 'ACTIVE'
        AND existing.delivery_enabled = TRUE
        AND existing.area_type = 'CITY'
        AND existing.city_id = '80cac1c7-b541-5725-be2f-89502fa0a937'::uuid
  );

