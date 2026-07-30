-- SKB v3 sections 22.4-22.5: customer ratings and comments linked to menu items.
CREATE TABLE customer_ratings (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    order_id UUID NOT NULL,
    menu_item_id UUID REFERENCES menu_items(id),
    rating INTEGER NOT NULL,
    comment TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING_MODERATION',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_customer_ratings_value CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT ck_customer_ratings_comment_not_blank CHECK (comment IS NULL OR btrim(comment) <> ''),
    CONSTRAINT ck_customer_ratings_status_valid CHECK (
        status IN ('PENDING_MODERATION', 'APPROVED', 'REJECTED', 'HIDDEN')),
    CONSTRAINT ck_customer_ratings_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_ratings_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL) OR
        (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_customer_ratings_version_non_negative CHECK (version >= 0)
);

CREATE TABLE customer_comments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    menu_item_id UUID REFERENCES menu_items(id),
    order_id UUID,
    body TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING_MODERATION',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_customer_comments_target CHECK (menu_item_id IS NOT NULL OR order_id IS NOT NULL),
    CONSTRAINT ck_customer_comments_body_not_blank CHECK (btrim(body) <> ''),
    CONSTRAINT ck_customer_comments_status_valid CHECK (
        status IN ('PENDING_MODERATION', 'APPROVED', 'REJECTED', 'HIDDEN')),
    CONSTRAINT ck_customer_comments_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_comments_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL) OR
        (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_customer_comments_version_non_negative CHECK (version >= 0)
);

CREATE UNIQUE INDEX uq_customer_ratings_customer_order_item
    ON customer_ratings (customer_id, order_id, COALESCE(menu_item_id, '00000000-0000-0000-0000-000000000000'::UUID))
    WHERE deleted_at IS NULL;
CREATE INDEX ix_customer_ratings_menu_item ON customer_ratings (menu_item_id, status);
CREATE INDEX ix_customer_ratings_customer ON customer_ratings (customer_id);
CREATE INDEX ix_customer_comments_menu_item ON customer_comments (menu_item_id, status);
CREATE INDEX ix_customer_comments_customer ON customer_comments (customer_id);
CREATE INDEX ix_customer_ratings_deleted_at ON customer_ratings (deleted_at);
CREATE INDEX ix_customer_comments_deleted_at ON customer_comments (deleted_at);
