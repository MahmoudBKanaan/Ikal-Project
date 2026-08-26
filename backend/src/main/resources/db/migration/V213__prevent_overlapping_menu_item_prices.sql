CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE menu_item_prices
    ADD CONSTRAINT uq_menu_item_prices_active_context_validity
    EXCLUDE USING gist (
        menu_item_id WITH =,
        (COALESCE(outlet_id, '00000000-0000-0000-0000-000000000000'::uuid)) WITH =,
        (COALESCE(sales_channel_id, '00000000-0000-0000-0000-000000000000'::uuid)) WITH =,
        (daterange(valid_from, valid_to, '[]')) WITH &&
    )
    WHERE (status = 'ACTIVE' AND deleted_at IS NULL);
