-- Canonical offer policy: backend eligibility, deterministic stacking and immutable order effects.
ALTER TABLE public_offers
    ADD COLUMN discount_type VARCHAR(30),
    ADD COLUMN discount_value NUMERIC(19,4),
    ADD COLUMN minimum_subtotal NUMERIC(19,4) NOT NULL DEFAULT 0,
    ADD COLUMN priority INTEGER NOT NULL DEFAULT 100,
    ADD COLUMN combinable BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN automatic_apply BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN sales_channel_id UUID REFERENCES sales_channels(id),
    ADD COLUMN per_customer_limit INTEGER,
    ADD COLUMN total_redemption_limit INTEGER;

ALTER TABLE public_offers
    ADD CONSTRAINT ck_public_offer_discount_policy CHECK (
        (discount_type IS NULL AND discount_value IS NULL)
        OR (discount_type IN ('PERCENTAGE', 'FIXED_AMOUNT', 'FIXED_ITEM_PRICE')
            AND discount_value IS NOT NULL AND discount_value > 0
            AND (discount_type <> 'PERCENTAGE' OR discount_value <= 100)
            AND (discount_type <> 'FIXED_ITEM_PRICE' OR menu_item_id IS NOT NULL))),
    ADD CONSTRAINT ck_public_offer_minimum_subtotal CHECK (minimum_subtotal >= 0),
    ADD CONSTRAINT ck_public_offer_limits CHECK (
        (per_customer_limit IS NULL OR per_customer_limit > 0)
        AND (total_redemption_limit IS NULL OR total_redemption_limit > 0));

-- Make the original dev offers executable while keeping their displayed promotional price.
UPDATE public_offers SET
    discount_type = 'PERCENTAGE', discount_value = 10.0000,
    minimum_subtotal = 28.0000, priority = 10, combinable = FALSE,
    promotional_price = NULL, currency = NULL,
    terms_en = '10% off orders of SAR 28 or more. Cannot be combined.',
    terms_ar = 'خصم 10٪ على الطلبات بقيمة 28 ر.س أو أكثر. لا يجمع مع عرض آخر.'
WHERE code = 'LUQMA_MEAL_28' AND discount_type IS NULL;

UPDATE public_offers SET
    discount_type = 'FIXED_AMOUNT', discount_value = 10.0000,
    minimum_subtotal = 49.0000, priority = 20, combinable = FALSE,
    promotional_price = NULL, currency = NULL,
    terms_en = 'SAR 10 off orders of SAR 49 or more. Cannot be combined.',
    terms_ar = 'خصم 10 ر.س على الطلبات بقيمة 49 ر.س أو أكثر. لا يجمع مع عرض آخر.'
WHERE code = 'FAMILY_SHARING' AND discount_type IS NULL;

CREATE INDEX ix_public_offers_pricing_eligibility
    ON public_offers (brand_id, sales_channel_id, priority, starts_at, ends_at)
    WHERE status = 'PUBLISHED' AND deleted_at IS NULL AND discount_type IS NOT NULL;

CREATE TABLE order_offer_snapshots (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id UUID NOT NULL REFERENCES orders(id),
    offer_id UUID NOT NULL REFERENCES public_offers(id),
    offer_code VARCHAR(80) NOT NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    discount_type VARCHAR(30) NOT NULL,
    discount_value NUMERIC(19,4) NOT NULL,
    discount_amount NUMERIC(19,4) NOT NULL,
    priority INTEGER NOT NULL,
    combinable BOOLEAN NOT NULL,
    explanation_en VARCHAR(500) NOT NULL,
    explanation_ar VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_order_offer_snapshot UNIQUE (order_id, offer_id),
    CONSTRAINT ck_order_offer_snapshot_amount CHECK (discount_amount > 0),
    CONSTRAINT ck_order_offer_snapshot_text CHECK (
        btrim(offer_code) <> '' AND btrim(title_en) <> '' AND btrim(title_ar) <> ''
        AND btrim(explanation_en) <> '' AND btrim(explanation_ar) <> ''),
    CONSTRAINT ck_order_offer_snapshot_type CHECK (
        discount_type IN ('PERCENTAGE', 'FIXED_AMOUNT', 'FIXED_ITEM_PRICE'))
);

CREATE INDEX ix_order_offer_snapshots_order ON order_offer_snapshots (order_id, priority, id);

CREATE TABLE offer_redemptions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    offer_id UUID NOT NULL REFERENCES public_offers(id),
    customer_id UUID REFERENCES customers(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    discount_amount NUMERIC(19,4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REDEEMED',
    redeemed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    reversed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_offer_redemption_order UNIQUE (offer_id, order_id),
    CONSTRAINT ck_offer_redemption_amount CHECK (discount_amount > 0),
    CONSTRAINT ck_offer_redemption_status CHECK (status IN ('REDEEMED', 'REVERSED')),
    CONSTRAINT ck_offer_redemption_reversal CHECK (
        (status = 'REDEEMED' AND reversed_at IS NULL)
        OR (status = 'REVERSED' AND reversed_at IS NOT NULL)),
    CONSTRAINT ck_offer_redemption_updated CHECK (updated_at >= created_at),
    CONSTRAINT ck_offer_redemption_version CHECK (version >= 0)
);

CREATE INDEX ix_offer_redemptions_offer_active
    ON offer_redemptions (offer_id, customer_id, redeemed_at)
    WHERE status = 'REDEEMED';
CREATE INDEX ix_offer_redemptions_order ON offer_redemptions (order_id);
