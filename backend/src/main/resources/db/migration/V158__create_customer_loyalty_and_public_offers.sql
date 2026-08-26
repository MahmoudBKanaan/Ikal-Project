-- MOB-19: authoritative customer loyalty balances and brand-owned public offers.
CREATE TABLE customer_loyalty_accounts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    customer_id UUID NOT NULL REFERENCES customers(id),
    points_balance BIGINT NOT NULL DEFAULT 0,
    lifetime_points_earned BIGINT NOT NULL DEFAULT 0,
    lifetime_points_redeemed BIGINT NOT NULL DEFAULT 0,
    tier_code VARCHAR(50) NOT NULL DEFAULT 'MEMBER',
    tier_name_en VARCHAR(100) NOT NULL DEFAULT 'Member',
    tier_name_ar VARCHAR(100) NOT NULL DEFAULT 'عضو',
    next_tier_points BIGINT,
    points_expiring BIGINT NOT NULL DEFAULT 0,
    points_expiry_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_customer_loyalty_account UNIQUE (customer_id),
    CONSTRAINT ck_customer_loyalty_balances_non_negative CHECK (
        points_balance >= 0 AND lifetime_points_earned >= 0
        AND lifetime_points_redeemed >= 0 AND points_expiring >= 0
        AND (next_tier_points IS NULL OR next_tier_points >= points_balance)),
    CONSTRAINT ck_customer_loyalty_tier_not_blank CHECK (
        btrim(tier_code) <> '' AND btrim(tier_name_en) <> '' AND btrim(tier_name_ar) <> ''),
    CONSTRAINT ck_customer_loyalty_expiry_pair CHECK (
        (points_expiring = 0 AND points_expiry_at IS NULL)
        OR (points_expiring > 0 AND points_expiry_at IS NOT NULL)),
    CONSTRAINT ck_customer_loyalty_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_loyalty_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_customer_loyalty_company ON customer_loyalty_accounts (ikal_company_id);

CREATE TABLE public_offers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    code VARCHAR(80) NOT NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255) NOT NULL,
    description_en TEXT NOT NULL,
    description_ar TEXT NOT NULL,
    terms_en TEXT,
    terms_ar TEXT,
    promotional_price NUMERIC(19,2),
    currency CHAR(3),
    menu_item_id UUID REFERENCES menu_items(id),
    image_url VARCHAR(1024),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_public_offer_brand_code UNIQUE (brand_id, code),
    CONSTRAINT ck_public_offer_text_not_blank CHECK (
        btrim(code) <> '' AND btrim(title_en) <> '' AND btrim(title_ar) <> ''
        AND btrim(description_en) <> '' AND btrim(description_ar) <> ''),
    CONSTRAINT ck_public_offer_price CHECK (
        (promotional_price IS NULL AND currency IS NULL)
        OR (promotional_price >= 0 AND currency ~ '^[A-Z]{3}$')),
    CONSTRAINT ck_public_offer_dates CHECK (ends_at IS NULL OR ends_at > starts_at),
    CONSTRAINT ck_public_offer_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_public_offer_sort_order CHECK (sort_order >= 0),
    CONSTRAINT ck_public_offer_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_public_offer_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_public_offers_published_brand
    ON public_offers (brand_id, sort_order, starts_at, ends_at)
    WHERE status = 'PUBLISHED' AND deleted_at IS NULL;

-- Existing customers receive a real zero balance. Points are only changed by future
-- audited earn/redeem flows; no design-only balance is inserted here.
INSERT INTO customer_loyalty_accounts (ikal_company_id, customer_id)
SELECT ikal_company_id, id
FROM customers
WHERE deleted_at IS NULL
ON CONFLICT (customer_id) DO NOTHING;

-- Initial Luqma catalog offers are server-owned published content, not frontend constants.
INSERT INTO public_offers (
    id, ikal_company_id, brand_id, code, title_en, title_ar,
    description_en, description_ar, promotional_price, currency,
    starts_at, status, sort_order)
SELECT seed.id, brand.ikal_company_id, brand.id, seed.code,
       seed.title_en, seed.title_ar, seed.description_en, seed.description_ar,
       seed.price, 'SAR', TIMESTAMPTZ '2026-01-01 00:00:00+03', 'PUBLISHED', seed.sort_order
FROM brands brand
CROSS JOIN (VALUES
    ('83000000-0000-4000-8000-000000000001'::uuid, 'LUQMA_MEAL_28',
     'Luqma meal offer', 'عرض وجبة لقمة',
     'Enjoy a selected Luqma meal at the published offer price.',
     'استمتع بوجبة لقمة مختارة بسعر العرض المنشور.', 28.00::numeric, 0),
    ('83000000-0000-4000-8000-000000000002'::uuid, 'FAMILY_SHARING',
     'Family sharing offer', 'عرض المشاركة العائلية',
     'A sharing offer prepared for family gatherings.',
     'عرض مشاركة مُعد للجمعات العائلية.', 49.00::numeric, 1)
) AS seed(id, code, title_en, title_ar, description_en, description_ar, price, sort_order)
WHERE brand.brand_code = 'LUQMA' AND brand.status = 'ACTIVE' AND brand.deleted_at IS NULL
ON CONFLICT (id) DO NOTHING;
