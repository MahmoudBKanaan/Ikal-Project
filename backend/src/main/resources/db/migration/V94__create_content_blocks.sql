-- SKB v3 section 23.2: ordered bilingual content blocks owned by public pages.
CREATE TABLE content_blocks (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    page_id UUID NOT NULL REFERENCES pages(id),
    block_key VARCHAR(100) NOT NULL,
    content_en TEXT NOT NULL,
    content_ar TEXT NOT NULL,
    type VARCHAR(50) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_content_blocks_page_block_key UNIQUE (page_id, block_key),
    CONSTRAINT ck_content_blocks_block_key_not_blank CHECK (btrim(block_key) <> ''),
    CONSTRAINT ck_content_blocks_content_en_not_blank CHECK (btrim(content_en) <> ''),
    CONSTRAINT ck_content_blocks_content_ar_not_blank CHECK (btrim(content_ar) <> ''),
    CONSTRAINT ck_content_blocks_type_valid CHECK (type IN (
        'HERO', 'RICH_TEXT', 'IMAGE', 'IMAGE_TEXT', 'CALL_TO_ACTION',
        'FEATURE_LIST', 'BRAND_GRID', 'CONTACT_DETAILS'
    )),
    CONSTRAINT ck_content_blocks_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_content_blocks_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_content_blocks_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_content_blocks_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_content_blocks_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_content_blocks_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_content_blocks_page_id_sort_order
    ON content_blocks (page_id, sort_order, block_key);
CREATE INDEX ix_content_blocks_page_id_status
    ON content_blocks (page_id, status);
CREATE INDEX ix_content_blocks_deleted_at ON content_blocks (deleted_at);
