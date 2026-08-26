ALTER TABLE promotion_coupon_batches
    ADD COLUMN total_redemption_limit INTEGER,
    ADD COLUMN per_customer_limit INTEGER;

UPDATE promotion_coupon_batches
SET total_redemption_limit = per_coupon_limit,
    per_customer_limit = per_coupon_limit
WHERE total_redemption_limit IS DISTINCT FROM per_coupon_limit
   OR per_customer_limit IS DISTINCT FROM per_coupon_limit;

ALTER TABLE promotion_coupon_batches
    ALTER COLUMN total_redemption_limit SET NOT NULL,
    ALTER COLUMN per_customer_limit SET NOT NULL,
    ADD CONSTRAINT ck_promotion_coupon_batches_total_limit
        CHECK (total_redemption_limit > 0),
    ADD CONSTRAINT ck_promotion_coupon_batches_customer_limit
        CHECK (per_customer_limit > 0 AND per_customer_limit <= total_redemption_limit);

ALTER TABLE public_offers ADD COLUMN deactivation_reason VARCHAR(500);
ALTER TABLE promotion_coupons ADD COLUMN deactivation_reason VARCHAR(500);
