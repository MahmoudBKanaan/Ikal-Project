-- Backend-owned public brand artwork and contact destinations.
-- Public clients must not carry runtime brand images or social destinations.

ALTER TABLE brand_contact_profiles
    ADD COLUMN image_url VARCHAR(1024),
    ADD COLUMN whatsapp_url VARCHAR(1024);

ALTER TABLE brand_contact_profiles
    ALTER COLUMN phone DROP NOT NULL,
    ALTER COLUMN email DROP NOT NULL,
    ALTER COLUMN google_maps_url DROP NOT NULL,
    ALTER COLUMN instagram_url DROP NOT NULL,
    ALTER COLUMN tiktok_url DROP NOT NULL,
    ALTER COLUMN snapchat_url DROP NOT NULL;

ALTER TABLE brand_contact_profiles
    ADD CONSTRAINT ck_brand_contact_image_url CHECK (
        image_url IS NULL
        OR image_url ~ '^/catalog/v1/brands/[a-z0-9_-]+\.webp$'
        OR image_url ~* '^https://'),
    ADD CONSTRAINT ck_brand_contact_whatsapp_https CHECK (
        whatsapp_url IS NULL OR whatsapp_url ~* '^https://(wa\.me|api\.whatsapp\.com)/');

UPDATE brand_contact_profiles profile
SET image_url = CASE brand.brand_code
        WHEN 'SHHALA' THEN '/catalog/v1/brands/shhala.webp'
        WHEN 'SHABAB' THEN '/catalog/v1/brands/shabab.webp'
        WHEN 'CHEESYPAL' THEN '/catalog/v1/brands/cheesypal.webp'
        WHEN 'LUQMA' THEN '/catalog/v1/brands/luqma.webp'
    END,
    whatsapp_url = 'https://wa.me/' || regexp_replace(profile.phone, '^\+', '')
FROM brands brand
WHERE brand.id = profile.brand_id
  AND brand.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
  AND profile.deleted_at IS NULL;

-- Preserve the approved bilingual portfolio names in the backend source of truth.
UPDATE brands
SET name_ar = CASE brand_code
        WHEN 'SHHALA' THEN 'شهلا'
        WHEN 'SHABAB' THEN 'شبب'
        WHEN 'CHEESYPAL' THEN 'تشيزي بال'
        WHEN 'LUQMA' THEN 'لقمة'
    END,
    normalized_search_text = ikal_normalize_arabic_search(
        (CASE brand_code
            WHEN 'SHHALA' THEN 'شهلا'
            WHEN 'SHABAB' THEN 'شبب'
            WHEN 'CHEESYPAL' THEN 'تشيزي بال'
            WHEN 'LUQMA' THEN 'لقمة'
        END) || ' ' || name_en
    ),
    updated_at = now()
WHERE brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
  AND deleted_at IS NULL;
