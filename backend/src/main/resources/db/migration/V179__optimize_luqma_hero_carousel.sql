-- The original Luqma seed repeated slides 1 and 2 and served 4970px originals
-- to a roughly 360dp mobile viewport. Keep one record per visual and point the
-- seeded records at mobile-sized, immutable assets.
DELETE FROM hero_images
WHERE id IN (
    '82000000-0000-4000-8000-000000000004'::uuid,
    '82000000-0000-4000-8000-000000000005'::uuid
)
AND brand_id = (
    SELECT id FROM brands WHERE brand_code = 'LUQMA' AND deleted_at IS NULL
);

UPDATE hero_images
SET seeded_source_path = regexp_replace(
        seeded_source_path,
        '/heroes/([0-9]+)\.webp$',
        '/heroes/mobile/\1.webp'
    ),
    pixel_width = 1280,
    pixel_height = 592,
    updated_at = now(),
    version = version + 1
WHERE brand_id = (
    SELECT id FROM brands WHERE brand_code = 'LUQMA' AND deleted_at IS NULL
)
AND seeded_source_path IN (
    '/catalog/v1/luqma/heroes/01.webp',
    '/catalog/v1/luqma/heroes/02.webp',
    '/catalog/v1/luqma/heroes/03.webp'
);

-- Flush deferred foreign-key checks before PostgreSQL builds indexes on the
-- PostgreSQL rejects index creation while this table has pending trigger events.
SET CONSTRAINTS ALL IMMEDIATE;

CREATE UNIQUE INDEX ux_hero_images_active_seeded_source
    ON hero_images (brand_id, seeded_source_path)
    WHERE deleted_at IS NULL AND seeded_source_path IS NOT NULL;

CREATE UNIQUE INDEX ux_hero_images_active_file_source
    ON hero_images (brand_id, file_asset_id)
    WHERE deleted_at IS NULL AND file_asset_id IS NOT NULL;
