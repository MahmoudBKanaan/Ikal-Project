-- Brand-owned home hero carousels. Luqma starts with the five slides previously
-- composed by the mobile frontend (three unique images, with slides 1 and 2 repeated).
CREATE TABLE hero_carousels (
    brand_id UUID PRIMARY KEY REFERENCES brands(id),
    minimum_images SMALLINT NOT NULL DEFAULT 1,
    maximum_images SMALLINT NOT NULL DEFAULT 10,
    aspect_width INTEGER NOT NULL DEFAULT 4970,
    aspect_height INTEGER NOT NULL DEFAULT 2297,
    aspect_tolerance NUMERIC(5,4) NOT NULL DEFAULT 0.0100,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_hero_carousels_image_limits
        CHECK (minimum_images = 1 AND maximum_images = 10),
    CONSTRAINT ck_hero_carousels_aspect_positive
        CHECK (aspect_width > 0 AND aspect_height > 0
            AND aspect_tolerance >= 0 AND aspect_tolerance <= 0.05),
    CONSTRAINT ck_hero_carousels_version_non_negative CHECK (version >= 0)
);

CREATE TABLE hero_images (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand_id UUID NOT NULL REFERENCES hero_carousels(brand_id),
    file_asset_id UUID REFERENCES file_assets(id),
    seeded_source_path VARCHAR(1024),
    alt_text_en VARCHAR(255) NOT NULL,
    alt_text_ar VARCHAR(255) NOT NULL,
    sort_order SMALLINT NOT NULL,
    pixel_width INTEGER NOT NULL,
    pixel_height INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_hero_images_exactly_one_source CHECK (
        (file_asset_id IS NOT NULL AND seeded_source_path IS NULL)
        OR (file_asset_id IS NULL AND seeded_source_path IS NOT NULL)),
    CONSTRAINT ck_hero_images_seeded_path_safe CHECK (
        seeded_source_path IS NULL
        OR seeded_source_path ~ '^/catalog/v1/[a-z0-9/_-]+\.webp$'),
    CONSTRAINT ck_hero_images_alt_text_en_not_blank CHECK (btrim(alt_text_en) <> ''),
    CONSTRAINT ck_hero_images_alt_text_ar_not_blank CHECK (btrim(alt_text_ar) <> ''),
    CONSTRAINT ck_hero_images_sort_order CHECK (sort_order BETWEEN 0 AND 9),
    CONSTRAINT ck_hero_images_dimensions_positive CHECK (pixel_width > 0 AND pixel_height > 0),
    CONSTRAINT ck_hero_images_current_aspect_ratio CHECK (
        abs((pixel_width::numeric / pixel_height::numeric) - (4970::numeric / 2297::numeric))
            <= 0.0100 * (4970::numeric / 2297::numeric)),
    CONSTRAINT ck_hero_images_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_hero_images_deleted_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_hero_images_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_hero_images_brand_order
    ON hero_images (brand_id, sort_order) WHERE deleted_at IS NULL;
CREATE INDEX ix_hero_images_file_asset
    ON hero_images (file_asset_id) WHERE deleted_at IS NULL;

CREATE OR REPLACE FUNCTION enforce_hero_carousel_image_count()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    affected_brand UUID;
    image_count INTEGER;
    minimum_count INTEGER;
    maximum_count INTEGER;
BEGIN
    affected_brand := COALESCE(NEW.brand_id, OLD.brand_id);
    SELECT minimum_images, maximum_images
      INTO minimum_count, maximum_count
      FROM hero_carousels
     WHERE brand_id = affected_brand;

    IF minimum_count IS NULL THEN
        RETURN NULL;
    END IF;

    SELECT count(*) INTO image_count
      FROM hero_images
     WHERE brand_id = affected_brand AND deleted_at IS NULL;

    IF image_count < minimum_count OR image_count > maximum_count THEN
        RAISE EXCEPTION 'hero carousel must contain between % and % images',
            minimum_count, maximum_count USING ERRCODE = '23514';
    END IF;
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER hero_carousel_image_count_constraint
AFTER INSERT OR UPDATE OR DELETE ON hero_images
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION enforce_hero_carousel_image_count();

INSERT INTO hero_carousels (brand_id)
SELECT id FROM brands WHERE brand_code = 'LUQMA' AND deleted_at IS NULL
ON CONFLICT (brand_id) DO NOTHING;

INSERT INTO hero_images (
    id, brand_id, seeded_source_path, alt_text_en, alt_text_ar,
    sort_order, pixel_width, pixel_height)
SELECT seed.id, brand.id, seed.source_path, seed.alt_en, seed.alt_ar,
       seed.sort_order, seed.pixel_width, seed.pixel_height
FROM brands brand
CROSS JOIN (VALUES
    ('82000000-0000-4000-8000-000000000001'::uuid, '/catalog/v1/luqma/heroes/01.webp', 'Luqma home offer 1', 'عرض لقمة الرئيسي 1', 0, 4970, 2297),
    ('82000000-0000-4000-8000-000000000002'::uuid, '/catalog/v1/luqma/heroes/02.webp', 'Luqma home offer 2', 'عرض لقمة الرئيسي 2', 1, 4970, 2297),
    ('82000000-0000-4000-8000-000000000003'::uuid, '/catalog/v1/luqma/heroes/03.webp', 'Luqma home offer 3', 'عرض لقمة الرئيسي 3', 2, 4971, 2297),
    ('82000000-0000-4000-8000-000000000004'::uuid, '/catalog/v1/luqma/heroes/01.webp', 'Luqma home offer 4', 'عرض لقمة الرئيسي 4', 3, 4970, 2297),
    ('82000000-0000-4000-8000-000000000005'::uuid, '/catalog/v1/luqma/heroes/02.webp', 'Luqma home offer 5', 'عرض لقمة الرئيسي 5', 4, 4970, 2297)
) AS seed(id, source_path, alt_en, alt_ar, sort_order, pixel_width, pixel_height)
WHERE brand.brand_code = 'LUQMA' AND brand.deleted_at IS NULL
ON CONFLICT (id) DO NOTHING;
