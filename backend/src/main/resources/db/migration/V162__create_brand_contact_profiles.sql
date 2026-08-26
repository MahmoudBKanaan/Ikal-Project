-- Brand-owned public contact destinations (phone, email, maps, social).
-- Values are backend records, not client placeholders. IFM may view and edit them.

CREATE TABLE brand_contact_profiles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    phone VARCHAR(16) NOT NULL,
    email VARCHAR(254) NOT NULL,
    google_maps_url VARCHAR(1024) NOT NULL,
    instagram_url VARCHAR(1024) NOT NULL,
    tiktok_url VARCHAR(1024) NOT NULL,
    snapchat_url VARCHAR(1024) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_brand_contact_phone_saudi CHECK (phone ~ '^\+966[1-9][0-9]{8}$'),
    CONSTRAINT ck_brand_contact_email CHECK (email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'),
    CONSTRAINT ck_brand_contact_maps_https CHECK (google_maps_url ~* '^https://'),
    CONSTRAINT ck_brand_contact_instagram_https CHECK (instagram_url ~* '^https://'),
    CONSTRAINT ck_brand_contact_tiktok_https CHECK (tiktok_url ~* '^https://'),
    CONSTRAINT ck_brand_contact_snapchat_https CHECK (snapchat_url ~* '^https://'),
    CONSTRAINT ck_brand_contact_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_brand_contact_deleted_pair CHECK (
        (deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_brand_contact_version_non_negative CHECK (version >= 0)
);

CREATE UNIQUE INDEX uq_brand_contact_active_brand
    ON brand_contact_profiles (brand_id)
    WHERE deleted_at IS NULL;

CREATE INDEX ix_brand_contact_company
    ON brand_contact_profiles (ikal_company_id)
    WHERE deleted_at IS NULL;

-- Synthetic but brand-specific Abha destinations. Maps land on the company city;
-- IFM can replace the URL with the exact branch place page.
INSERT INTO brand_contact_profiles (
    id, ikal_company_id, brand_id, phone, email,
    google_maps_url, instagram_url, tiktok_url, snapchat_url
)
SELECT
    md5('brand-contact-' || brand.brand_code)::uuid,
    brand.ikal_company_id,
    brand.id,
    CASE brand.brand_code
        WHEN 'LUQMA' THEN '+966172268400'
        WHEN 'SHHALA' THEN '+966172268101'
        WHEN 'SHABAB' THEN '+966172268102'
        WHEN 'CHEESYPAL' THEN '+966172268103'
    END,
    'hello.' || lower(brand.brand_code) || '@ikal.sa',
    'https://www.google.com/maps/search/?api=1&query='
        || CASE brand.brand_code
            WHEN 'LUQMA' THEN 'Luqma+Abha+18.216667,42.505278'
            WHEN 'SHHALA' THEN 'SHHala+Abha+18.217200,42.504800'
            WHEN 'SHABAB' THEN 'SHabab+Abha+18.215900,42.506100'
            WHEN 'CHEESYPAL' THEN 'CheesyPal+Abha+18.216400,42.503900'
        END,
    'https://www.instagram.com/' || lower(brand.brand_code) || '.ikal',
    'https://www.tiktok.com/@' || lower(brand.brand_code) || '.ikal',
    'https://www.snapchat.com/add/' || lower(brand.brand_code) || '.ikal'
FROM brands brand
WHERE brand.brand_code IN ('LUQMA', 'SHHALA', 'SHABAB', 'CHEESYPAL')
  AND brand.deleted_at IS NULL
ON CONFLICT (id) DO UPDATE SET
    phone = EXCLUDED.phone,
    email = EXCLUDED.email,
    google_maps_url = EXCLUDED.google_maps_url,
    instagram_url = EXCLUDED.instagram_url,
    tiktok_url = EXCLUDED.tiktok_url,
    snapchat_url = EXCLUDED.snapchat_url,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();
