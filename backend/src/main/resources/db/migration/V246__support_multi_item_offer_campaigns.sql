-- IFM-12: an offer campaign may target zero (all), one, or many menu items.
-- Keep public_offers.menu_item_id as a compatibility summary while the relation is
-- the authoritative campaign targeting model.
CREATE TABLE promotion_menu_items (
    promotion_id UUID NOT NULL REFERENCES public_offers(id) ON DELETE CASCADE,
    menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    sort_order INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (promotion_id, menu_item_id),
    CONSTRAINT uq_promotion_menu_items_order UNIQUE (promotion_id, sort_order),
    CONSTRAINT ck_promotion_menu_items_order_non_negative CHECK (sort_order >= 0)
);

CREATE INDEX ix_promotion_menu_items_item
    ON promotion_menu_items (menu_item_id, promotion_id);

INSERT INTO promotion_menu_items (promotion_id, menu_item_id, sort_order)
SELECT id, menu_item_id, 0
FROM public_offers
WHERE menu_item_id IS NOT NULL
ON CONFLICT (promotion_id, menu_item_id) DO NOTHING;

CREATE FUNCTION validate_promotion_menu_item_scope()
RETURNS TRIGGER AS $$
DECLARE
    offer_company_id UUID;
    offer_brand_id UUID;
    item_company_id UUID;
    item_brand_id UUID;
BEGIN
    SELECT ikal_company_id, brand_id
      INTO offer_company_id, offer_brand_id
      FROM public_offers
     WHERE id = NEW.promotion_id AND deleted_at IS NULL;

    SELECT ikal_company_id, brand_id
      INTO item_company_id, item_brand_id
      FROM menu_items
     WHERE id = NEW.menu_item_id AND deleted_at IS NULL;

    IF offer_company_id IS NULL OR item_company_id IS NULL
       OR offer_company_id <> item_company_id
       OR offer_brand_id <> item_brand_id THEN
        RAISE EXCEPTION 'promotion menu item must belong to the same company and brand'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_promotion_menu_items_scope
BEFORE INSERT OR UPDATE OF promotion_id, menu_item_id
ON promotion_menu_items
FOR EACH ROW EXECUTE FUNCTION validate_promotion_menu_item_scope();

COMMENT ON TABLE promotion_menu_items IS
    'Authoritative zero-to-many menu-item targets for an offer campaign; zero rows means all items.';
COMMENT ON COLUMN public_offers.menu_item_id IS
    'Compatibility summary containing the first targeted item; use promotion_menu_items for campaign eligibility.';
