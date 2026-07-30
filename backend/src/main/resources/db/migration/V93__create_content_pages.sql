-- SKB v3 section 23.1: bilingual public content pages with controlled publication state.
CREATE TABLE pages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(160) NOT NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    page_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_pages_slug UNIQUE (slug),
    CONSTRAINT ck_pages_slug_not_blank CHECK (btrim(slug) <> ''),
    CONSTRAINT ck_pages_slug_format CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    CONSTRAINT ck_pages_title_en_not_blank CHECK (btrim(title_en) <> ''),
    CONSTRAINT ck_pages_title_ar_not_blank CHECK (btrim(title_ar) <> ''),
    CONSTRAINT ck_pages_page_type_valid CHECK (page_type IN (
        'HOME', 'ABOUT', 'BRANDS', 'SERVICES', 'CONTACT', 'CAREERS', 'FAQ',
        'PRIVACY_POLICY', 'TERMS', 'COOKIE_POLICY', 'REFUND_POLICY', 'DELIVERY_POLICY'
    )),
    CONSTRAINT ck_pages_status_valid CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_pages_published_at_required
        CHECK (
            (status = 'DRAFT' AND published_at IS NULL)
            OR (status = 'PUBLISHED' AND published_at IS NOT NULL)
            OR status = 'ARCHIVED'
        ),
    CONSTRAINT ck_pages_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_pages_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_pages_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_pages_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_pages_status ON pages (status);
CREATE INDEX ix_pages_page_type ON pages (page_type);
CREATE INDEX ix_pages_deleted_at ON pages (deleted_at);
