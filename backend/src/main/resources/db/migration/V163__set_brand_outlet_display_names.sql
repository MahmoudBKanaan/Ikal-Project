-- Public and customer surfaces must show bilingual outlet names, never identifiers.
UPDATE outlets outlet
SET name_en = brand.name_en || ' Abha',
    name_ar = 'فرع ' || brand.name_ar,
    city = 'Abha',
    address_en = COALESCE(NULLIF(btrim(outlet.address_en), ''), 'Abha, Asir'),
    address_ar = COALESCE(NULLIF(btrim(outlet.address_ar), ''), 'أبها، عسير'),
    latitude = COALESCE(outlet.latitude, 18.216667),
    longitude = COALESCE(outlet.longitude, 42.505278),
    updated_at = now()
FROM brands brand
WHERE outlet.brand_id = brand.id
  AND outlet.deleted_at IS NULL
  AND brand.deleted_at IS NULL
  AND brand.brand_code IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL')
  AND outlet.is_default = TRUE;
