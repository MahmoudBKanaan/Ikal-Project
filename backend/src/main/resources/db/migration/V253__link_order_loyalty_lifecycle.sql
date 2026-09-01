ALTER TABLE loyalty_transactions
    DROP CONSTRAINT ck_loyalty_transaction_type,
    DROP CONSTRAINT ck_loyalty_transaction_points;

ALTER TABLE loyalty_transactions
    ADD CONSTRAINT ck_loyalty_transaction_type CHECK (transaction_type IN
        ('EARN','EARN_REVERSAL','REDEEM','EXPIRE','REFUND','MANUAL_ADJUSTMENT',
         'REDEMPTION_REVERSAL','OPENING_BALANCE')),
    ADD CONSTRAINT ck_loyalty_transaction_points CHECK (
        points <> 0
        AND ((transaction_type IN
                ('EARN','REFUND','REDEMPTION_REVERSAL','OPENING_BALANCE')
              AND points > 0)
          OR (transaction_type IN ('EARN_REVERSAL','REDEEM','EXPIRE')
              AND points < 0)
          OR transaction_type = 'MANUAL_ADJUSTMENT'));

DROP VIEW loyalty_account_balances;
CREATE VIEW loyalty_account_balances AS
SELECT account.id AS account_id, account.ikal_company_id, account.customer_id,
       COALESCE(sum(entry.points), 0)::bigint AS points_balance,
       COALESCE(sum(entry.points) FILTER
           (WHERE entry.transaction_type IN
              ('EARN','EARN_REVERSAL','OPENING_BALANCE')), 0)::bigint
           AS lifetime_points_earned,
       -COALESCE(sum(entry.points) FILTER
           (WHERE entry.transaction_type = 'REDEEM'), 0)::bigint
           AS lifetime_points_redeemed
FROM customer_loyalty_accounts account
LEFT JOIN loyalty_transactions entry ON entry.account_id = account.id
GROUP BY account.id, account.ikal_company_id, account.customer_id;

ALTER TABLE customer_loyalty_accounts
    DROP CONSTRAINT ck_customer_loyalty_balances_non_negative,
    ADD CONSTRAINT ck_customer_loyalty_balances_non_negative CHECK (
        lifetime_points_earned >= 0
        AND lifetime_points_redeemed >= 0
        AND points_expiring >= 0
        AND (next_tier_points IS NULL
             OR next_tier_points >= GREATEST(points_balance, 0)));

CREATE TABLE order_loyalty_accruals (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    customer_id UUID NOT NULL REFERENCES customers(id),
    rule_id UUID NOT NULL REFERENCES loyalty_rules(id),
    rule_code VARCHAR(80) NOT NULL,
    rule_version INTEGER NOT NULL,
    points_per_sar NUMERIC(19,4) NOT NULL,
    eligible_amount NUMERIC(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    points BIGINT NOT NULL,
    reversed_points BIGINT NOT NULL DEFAULT 0,
    expires_at TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    awarded_transaction_id UUID REFERENCES loyalty_transactions(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID REFERENCES app_users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID REFERENCES app_users(id),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_order_loyalty_accrual_order UNIQUE (order_id),
    CONSTRAINT ck_order_loyalty_accrual_amount CHECK (eligible_amount > 0),
    CONSTRAINT ck_order_loyalty_accrual_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_order_loyalty_accrual_points CHECK (
        points > 0 AND reversed_points BETWEEN 0 AND points),
    CONSTRAINT ck_order_loyalty_accrual_rate CHECK (points_per_sar > 0),
    CONSTRAINT ck_order_loyalty_accrual_rule_version CHECK (rule_version > 0),
    CONSTRAINT ck_order_loyalty_accrual_status CHECK (status IN
        ('PENDING','AWARDED','PARTIALLY_REVERSED','REVERSED','VOID')),
    CONSTRAINT ck_order_loyalty_accrual_text CHECK (btrim(rule_code) <> ''),
    CONSTRAINT ck_order_loyalty_accrual_updated CHECK (updated_at >= created_at),
    CONSTRAINT ck_order_loyalty_accrual_version CHECK (version >= 0)
);

CREATE INDEX ix_order_loyalty_accrual_status
    ON order_loyalty_accruals (status, updated_at, order_id);
CREATE INDEX ix_order_loyalty_accrual_customer
    ON order_loyalty_accruals (ikal_company_id, customer_id, created_at DESC);
