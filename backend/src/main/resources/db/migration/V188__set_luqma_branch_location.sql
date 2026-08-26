-- Coordinates resolved from the Luqma branch's published Google Maps link.
-- They remain editable through the existing outlet management API.
UPDATE outlets outlet
SET latitude = 18.260934,
    longitude = 42.617525,
    updated_at = now()
FROM brands brand
WHERE outlet.brand_id = brand.id
  AND outlet.deleted_at IS NULL
  AND brand.deleted_at IS NULL
  AND brand.brand_code = 'LUQMA'
  AND outlet.is_default = TRUE;
