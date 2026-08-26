-- IFM-12: public_offers is the campaign aggregate used by authoring, simulation and checkout.
ALTER TABLE public_offers
    ADD COLUMN promotion_type VARCHAR(30) NOT NULL DEFAULT 'ORDER_DISCOUNT',
    ADD COLUMN audience_type VARCHAR(30) NOT NULL DEFAULT 'ALL_CUSTOMERS',
    ADD COLUMN audience_segment_code VARCHAR(80),
    ADD COLUMN conditions JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN effect_rules JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN published_at TIMESTAMPTZ,
    ADD COLUMN published_by UUID,
    ADD COLUMN deactivated_at TIMESTAMPTZ,
    ADD COLUMN deactivated_by UUID;

ALTER TABLE public_offers
    ADD CONSTRAINT ck_public_offer_promotion_type CHECK (
        promotion_type IN ('ORDER_DISCOUNT','ITEM_DISCOUNT','FIXED_ITEM_PRICE','FREE_DELIVERY')),
    ADD CONSTRAINT ck_public_offer_audience_type CHECK (
        audience_type IN ('ALL_CUSTOMERS','AUTHENTICATED','NEW_CUSTOMERS','SEGMENT')),
    ADD CONSTRAINT ck_public_offer_audience_segment CHECK (
        (audience_type = 'SEGMENT' AND audience_segment_code IS NOT NULL AND btrim(audience_segment_code) <> '')
        OR (audience_type <> 'SEGMENT' AND audience_segment_code IS NULL)),
    ADD CONSTRAINT ck_public_offer_publication_actor CHECK (
        (published_at IS NULL AND published_by IS NULL) OR
        (published_at IS NOT NULL AND published_by IS NOT NULL)),
    ADD CONSTRAINT ck_public_offer_deactivation_actor CHECK (
        (deactivated_at IS NULL AND deactivated_by IS NULL) OR
        (deactivated_at IS NOT NULL AND deactivated_by IS NOT NULL));

CREATE TABLE promotion_coupon_batches (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    promotion_id UUID NOT NULL REFERENCES public_offers(id),
    batch_code VARCHAR(80) NOT NULL,
    quantity INTEGER NOT NULL,
    prefix VARCHAR(20),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ,
    per_coupon_limit INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NOT NULL,
    CONSTRAINT uq_promotion_coupon_batch UNIQUE (ikal_company_id, batch_code),
    CONSTRAINT ck_promotion_coupon_batch_text CHECK (btrim(batch_code) <> ''),
    CONSTRAINT ck_promotion_coupon_batch_quantity CHECK (quantity BETWEEN 1 AND 10000),
    CONSTRAINT ck_promotion_coupon_batch_dates CHECK (ends_at IS NULL OR ends_at > starts_at),
    CONSTRAINT ck_promotion_coupon_batch_limit CHECK (per_coupon_limit > 0)
);

CREATE TABLE promotion_coupons (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    promotion_id UUID NOT NULL REFERENCES public_offers(id),
    batch_id UUID REFERENCES promotion_coupon_batches(id),
    code VARCHAR(80) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ,
    total_redemption_limit INTEGER NOT NULL DEFAULT 1,
    per_customer_limit INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deactivated_at TIMESTAMPTZ,
    deactivated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_promotion_coupon_code UNIQUE (ikal_company_id, code),
    CONSTRAINT ck_promotion_coupon_code CHECK (code ~ '^[A-Z0-9_-]{3,80}$'),
    CONSTRAINT ck_promotion_coupon_dates CHECK (ends_at IS NULL OR ends_at > starts_at),
    CONSTRAINT ck_promotion_coupon_limits CHECK (total_redemption_limit > 0 AND per_customer_limit > 0),
    CONSTRAINT ck_promotion_coupon_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_promotion_coupon_deactivation CHECK (
        (status = 'ACTIVE' AND deactivated_at IS NULL AND deactivated_by IS NULL) OR
        (status = 'INACTIVE' AND deactivated_at IS NOT NULL AND deactivated_by IS NOT NULL))
);

CREATE TABLE promotion_coupon_redemptions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    coupon_id UUID NOT NULL REFERENCES promotion_coupons(id),
    promotion_id UUID NOT NULL REFERENCES public_offers(id),
    customer_id UUID REFERENCES customers(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    discount_amount NUMERIC(19,4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REDEEMED',
    redeemed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_promotion_coupon_redemption UNIQUE (coupon_id, order_id),
    CONSTRAINT ck_promotion_coupon_redemption_amount CHECK (discount_amount > 0),
    CONSTRAINT ck_promotion_coupon_redemption_status CHECK (status IN ('REDEEMED','REVERSED'))
);

CREATE INDEX ix_promotion_coupons_lookup
    ON promotion_coupons (ikal_company_id, upper(code), status, starts_at, ends_at);
CREATE INDEX ix_promotion_coupon_redemptions_search
    ON promotion_coupon_redemptions (ikal_company_id, promotion_id, coupon_id, redeemed_at DESC);

-- Migrate the seeded compatibility promotion into the actual campaign aggregate when possible.
INSERT INTO public_offers (
    ikal_company_id, brand_id, code, title_en, title_ar, description_en, description_ar,
    starts_at, status, discount_type, discount_value, minimum_subtotal, priority,
    combinable, automatic_apply, promotion_type, audience_type)
SELECT p.ikal_company_id, p.brand_id, p.code, p.name_en, p.name_ar,
       COALESCE(p.notes, p.name_en), COALESCE(p.notes, p.name_ar),
       COALESCE(p.issued_at, p.created_at),
       CASE WHEN p.status = 'PUBLISHED' THEN 'PUBLISHED' ELSE 'DRAFT' END,
       'PERCENTAGE', COALESCE(p.rate, p.amount, 10), 0, 100, FALSE, FALSE,
       'ORDER_DISCOUNT', 'ALL_CUSTOMERS'
FROM promotions p
WHERE p.family = 'PROMOTION' AND p.deleted_at IS NULL AND p.brand_id IS NOT NULL
ON CONFLICT (brand_id, code) DO NOTHING;
