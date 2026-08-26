-- Canonical Saudi city and neighborhood catalogue (National Address snapshot).
-- Cities and neighborhoods are permanent reference data. Customers never write these rows.

CREATE TABLE saudi_cities (
    id UUID PRIMARY KEY,
    official_code VARCHAR(32) NOT NULL,
    region_official_code VARCHAR(32),
    name_ar VARCHAR(200) NOT NULL,
    name_en VARCHAR(200) NOT NULL,
    normalized_search_text TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_saudi_cities_official_code UNIQUE (official_code),
    CONSTRAINT ck_saudi_cities_official_code_not_blank CHECK (btrim(official_code) <> ''),
    CONSTRAINT ck_saudi_cities_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_saudi_cities_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_saudi_cities_search_not_blank CHECK (btrim(normalized_search_text) <> ''),
    CONSTRAINT ck_saudi_cities_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_saudi_cities_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_saudi_cities_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_saudi_cities_version_non_negative CHECK (version >= 0)
);

CREATE TABLE saudi_neighborhoods (
    id UUID PRIMARY KEY,
    city_id UUID NOT NULL REFERENCES saudi_cities(id),
    official_code VARCHAR(32) NOT NULL,
    name_ar VARCHAR(200) NOT NULL,
    name_en VARCHAR(200) NOT NULL,
    normalized_search_text TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_saudi_neighborhoods_official_code UNIQUE (official_code),
    CONSTRAINT uq_saudi_neighborhoods_city_official_code UNIQUE (city_id, official_code),
    CONSTRAINT uq_saudi_neighborhoods_id_city UNIQUE (id, city_id),
    CONSTRAINT ck_saudi_neighborhoods_official_code_not_blank CHECK (btrim(official_code) <> ''),
    CONSTRAINT ck_saudi_neighborhoods_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_saudi_neighborhoods_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_saudi_neighborhoods_search_not_blank CHECK (btrim(normalized_search_text) <> ''),
    CONSTRAINT ck_saudi_neighborhoods_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_saudi_neighborhoods_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_saudi_neighborhoods_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_saudi_neighborhoods_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_saudi_cities_status_active
    ON saudi_cities (status) WHERE deleted_at IS NULL AND status = 'ACTIVE';
CREATE INDEX ix_saudi_cities_name_ar
    ON saudi_cities (name_ar) WHERE deleted_at IS NULL;
CREATE INDEX ix_saudi_cities_name_en
    ON saudi_cities (lower(name_en)) WHERE deleted_at IS NULL;
CREATE INDEX ix_saudi_cities_normalized_search
    ON saudi_cities (normalized_search_text) WHERE deleted_at IS NULL;

CREATE INDEX ix_saudi_neighborhoods_city_id
    ON saudi_neighborhoods (city_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_saudi_neighborhoods_status_active
    ON saudi_neighborhoods (city_id, status) WHERE deleted_at IS NULL AND status = 'ACTIVE';
CREATE INDEX ix_saudi_neighborhoods_name_ar
    ON saudi_neighborhoods (city_id, name_ar) WHERE deleted_at IS NULL;
CREATE INDEX ix_saudi_neighborhoods_name_en
    ON saudi_neighborhoods (city_id, lower(name_en)) WHERE deleted_at IS NULL;
CREATE INDEX ix_saudi_neighborhoods_normalized_search
    ON saudi_neighborhoods (city_id, normalized_search_text) WHERE deleted_at IS NULL;

COMMENT ON TABLE saudi_cities IS
    'Permanent National Address city catalogue. Customers cannot create or edit rows.';
COMMENT ON TABLE saudi_neighborhoods IS
    'Permanent National Address neighborhood/district catalogue. Each row belongs to exactly one city.';
