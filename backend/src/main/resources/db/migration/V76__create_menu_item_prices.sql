-- SKB v3 section 19.7: dated menu-item prices with optional outlet and channel scope.
CREATE TABLE menu_item_prices (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    outlet_id UUID REFERENCES outlets(id),
    sales_channel_id UUID REFERENCES sales_channels(id),
    price NUMERIC(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    tax_included BOOLEAN NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_menu_item_prices_price_non_negative CHECK (price >= 0),
    CONSTRAINT ck_menu_item_prices_currency_iso CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_menu_item_prices_valid_range CHECK (valid_to IS NULL OR valid_to >= valid_from),
    CONSTRAINT ck_menu_item_prices_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_menu_item_prices_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_menu_item_prices_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_menu_item_prices_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_menu_item_prices_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_menu_item_prices_item_effective
    ON menu_item_prices (menu_item_id, status, valid_from, valid_to);
CREATE INDEX ix_menu_item_prices_outlet_id ON menu_item_prices (outlet_id);
CREATE INDEX ix_menu_item_prices_sales_channel_id ON menu_item_prices (sales_channel_id);
CREATE INDEX ix_menu_item_prices_deleted_at ON menu_item_prices (deleted_at);
