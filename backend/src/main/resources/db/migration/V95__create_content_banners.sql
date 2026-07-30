-- SKB v3 section 23.3: bilingual public banners with optional Brand scope.
CREATE TABLE banners (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand_id UUID REFERENCES brands(id),
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    image_file_id VARCHAR(255) NOT NULL,
    target_url VARCHAR(2048),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_banners_title_en_not_blank CHECK (btrim(title_en) <> ''),
    CONSTRAINT ck_banners_title_ar_not_blank CHECK (btrim(title_ar) <> ''),
    CONSTRAINT ck_banners_image_file_id_not_blank CHECK (btrim(image_file_id) <> ''),
    CONSTRAINT ck_banners_target_url_not_blank CHECK (target_url IS NULL OR btrim(target_url) <> ''),
    CONSTRAINT ck_banners_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_banners_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_banners_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_banners_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_banners_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_banners_brand_id_status ON banners (brand_id, status);
CREATE INDEX ix_banners_status ON banners (status);
CREATE INDEX ix_banners_deleted_at ON banners (deleted_at);
