-- IFM-13: retire document-shaped loyalty/wallet storage and activate typed,
-- append-only ledgers. Legacy rows remain immutable forensic history.
ALTER TABLE loyalty_rules RENAME TO legacy_loyalty_rule_documents;
ALTER TABLE loyalty_tiers RENAME TO legacy_loyalty_tier_documents;
ALTER TABLE loyalty_transactions RENAME TO legacy_loyalty_transaction_documents;
ALTER TABLE wallet_accounts RENAME TO legacy_wallet_account_documents;
ALTER TABLE wallet_transactions RENAME TO legacy_wallet_transaction_documents;

CREATE TABLE loyalty_rules (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    brand_id UUID REFERENCES brands(id),
    sales_channel_id UUID REFERENCES sales_channels(id),
    code VARCHAR(80) NOT NULL,
    rule_version INTEGER NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    rule_type VARCHAR(20) NOT NULL,
    points_per_sar NUMERIC(19,4),
    sar_per_point NUMERIC(19,4),
    minimum_points BIGINT NOT NULL DEFAULT 0,
    expiry_days INTEGER,
    scope_type VARCHAR(30) NOT NULL,
    scope_id UUID,
    valid_from TIMESTAMPTZ NOT NULL,
    valid_to TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID REFERENCES app_users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID REFERENCES app_users(id),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_loyalty_rule_version UNIQUE
        (ikal_company_id, code, rule_version),
    CONSTRAINT ck_loyalty_rule_names CHECK
        (btrim(code) <> '' AND btrim(name_en) <> '' AND btrim(name_ar) <> ''),
    CONSTRAINT ck_loyalty_rule_type CHECK
        (rule_type IN ('EARN','REDEEM','EXPIRY')),
    CONSTRAINT ck_loyalty_rule_values CHECK (
        (rule_type = 'EARN' AND points_per_sar > 0
            AND sar_per_point IS NULL AND expiry_days IS NULL)
        OR (rule_type = 'REDEEM' AND sar_per_point > 0
            AND points_per_sar IS NULL AND expiry_days IS NULL)
        OR (rule_type = 'EXPIRY' AND expiry_days > 0
            AND points_per_sar IS NULL AND sar_per_point IS NULL)),
    CONSTRAINT ck_loyalty_rule_scope CHECK (
        scope_type IN ('IKAL_COMPANY','BRAND','SALES_CHANNEL')
        AND ((scope_type = 'IKAL_COMPANY' AND scope_id IS NULL)
          OR (scope_type <> 'IKAL_COMPANY' AND scope_id IS NOT NULL))),
    CONSTRAINT ck_loyalty_rule_dates CHECK
        (valid_to IS NULL OR valid_to > valid_from),
    CONSTRAINT ck_loyalty_rule_status CHECK
        (status IN ('DRAFT','ACTIVE','INACTIVE')),
    CONSTRAINT ck_loyalty_rule_version_positive CHECK
        (rule_version > 0 AND version >= 0)
);
CREATE INDEX ix_loyalty_rules_active
    ON loyalty_rules (ikal_company_id, rule_type, valid_from, valid_to)
    WHERE status = 'ACTIVE';

CREATE TABLE loyalty_tiers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    code VARCHAR(80) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    threshold_points BIGINT NOT NULL,
    benefits JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID REFERENCES app_users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID REFERENCES app_users(id),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_loyalty_tier_code UNIQUE (ikal_company_id, code),
    CONSTRAINT uq_loyalty_tier_threshold UNIQUE
        (ikal_company_id, threshold_points),
    CONSTRAINT ck_loyalty_tier_names CHECK
        (btrim(code) <> '' AND btrim(name_en) <> '' AND btrim(name_ar) <> ''),
    CONSTRAINT ck_loyalty_tier_threshold CHECK (threshold_points >= 0),
    CONSTRAINT ck_loyalty_tier_status CHECK
        (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_loyalty_tier_version CHECK (version >= 0)
);

CREATE TABLE loyalty_transactions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    account_id UUID NOT NULL REFERENCES customer_loyalty_accounts(id),
    transaction_type VARCHAR(30) NOT NULL,
    points BIGINT NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    source_id VARCHAR(120) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    audit_reference VARCHAR(120) NOT NULL,
    expires_at TIMESTAMPTZ,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID REFERENCES app_users(id),
    CONSTRAINT uq_loyalty_transaction_source UNIQUE
        (account_id, transaction_type, source_type, source_id),
    CONSTRAINT ck_loyalty_transaction_type CHECK (transaction_type IN
        ('EARN','REDEEM','EXPIRE','REFUND','MANUAL_ADJUSTMENT',
         'REDEMPTION_REVERSAL','OPENING_BALANCE')),
    CONSTRAINT ck_loyalty_transaction_points CHECK (
        points <> 0
        AND ((transaction_type IN
            ('EARN','REFUND','REDEMPTION_REVERSAL','OPENING_BALANCE')
              AND points > 0)
          OR (transaction_type IN ('REDEEM','EXPIRE') AND points < 0)
          OR transaction_type = 'MANUAL_ADJUSTMENT')),
    CONSTRAINT ck_loyalty_transaction_text CHECK (
        btrim(source_type) <> '' AND btrim(source_id) <> ''
        AND btrim(reason) <> '' AND btrim(audit_reference) <> '')
);
CREATE INDEX ix_loyalty_transactions_account
    ON loyalty_transactions (account_id, occurred_at DESC, id DESC);

CREATE TABLE loyalty_point_allocations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    debit_transaction_id UUID NOT NULL REFERENCES loyalty_transactions(id),
    credit_transaction_id UUID NOT NULL REFERENCES loyalty_transactions(id),
    points BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_loyalty_point_allocation UNIQUE
        (debit_transaction_id, credit_transaction_id),
    CONSTRAINT ck_loyalty_point_allocation_positive CHECK (points > 0)
);
CREATE INDEX ix_loyalty_allocations_credit
    ON loyalty_point_allocations (credit_transaction_id);

CREATE TABLE wallet_accounts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    customer_id UUID NOT NULL REFERENCES customers(id),
    currency CHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_wallet_account_customer_currency UNIQUE
        (customer_id, currency),
    CONSTRAINT ck_wallet_account_currency CHECK
        (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_wallet_account_status CHECK
        (status IN ('ACTIVE','SUSPENDED','CLOSED')),
    CONSTRAINT ck_wallet_account_version CHECK (version >= 0)
);

CREATE TABLE wallet_transactions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    account_id UUID NOT NULL REFERENCES wallet_accounts(id),
    transaction_type VARCHAR(30) NOT NULL,
    amount NUMERIC(19,4) NOT NULL,
    currency CHAR(3) NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    source_id VARCHAR(120) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    audit_reference VARCHAR(120) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID REFERENCES app_users(id),
    CONSTRAINT uq_wallet_transaction_source UNIQUE
        (account_id, transaction_type, source_type, source_id),
    CONSTRAINT ck_wallet_transaction_type CHECK (transaction_type IN
        ('CREDIT','DEBIT','REFUND','MANUAL_ADJUSTMENT','OPENING_BALANCE')),
    CONSTRAINT ck_wallet_transaction_amount CHECK (
        amount <> 0
        AND ((transaction_type IN ('CREDIT','REFUND','OPENING_BALANCE')
              AND amount > 0)
          OR (transaction_type = 'DEBIT' AND amount < 0)
          OR transaction_type = 'MANUAL_ADJUSTMENT')),
    CONSTRAINT ck_wallet_transaction_currency CHECK
        (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_wallet_transaction_text CHECK (
        btrim(source_type) <> '' AND btrim(source_id) <> ''
        AND btrim(reason) <> '' AND btrim(audit_reference) <> '')
);
CREATE INDEX ix_wallet_transactions_account
    ON wallet_transactions (account_id, occurred_at DESC, id DESC);

CREATE VIEW loyalty_account_balances AS
SELECT account.id AS account_id, account.ikal_company_id, account.customer_id,
       COALESCE(sum(entry.points), 0)::bigint AS points_balance,
       COALESCE(sum(entry.points) FILTER
           (WHERE entry.transaction_type IN ('EARN','OPENING_BALANCE')), 0)::bigint
           AS lifetime_points_earned,
       -COALESCE(sum(entry.points) FILTER
           (WHERE entry.transaction_type = 'REDEEM'), 0)::bigint
           AS lifetime_points_redeemed
FROM customer_loyalty_accounts account
LEFT JOIN loyalty_transactions entry ON entry.account_id = account.id
GROUP BY account.id, account.ikal_company_id, account.customer_id;

CREATE VIEW wallet_account_balances AS
SELECT account.id AS account_id, account.ikal_company_id, account.customer_id,
       account.currency, COALESCE(sum(entry.amount), 0)::numeric(19,4) AS balance
FROM wallet_accounts account
LEFT JOIN wallet_transactions entry ON entry.account_id = account.id
GROUP BY account.id, account.ikal_company_id, account.customer_id,
         account.currency;

INSERT INTO loyalty_rules (
    id, ikal_company_id, code, rule_version, name_en, name_ar, rule_type,
    points_per_sar, minimum_points, scope_type, valid_from, status,
    created_at, created_by, updated_at, updated_by, version)
SELECT id, ikal_company_id, code, 1, name_en, name_ar, 'EARN',
       COALESCE(amount, 1), 0, 'IKAL_COMPANY', created_at, 'ACTIVE',
       created_at, created_by, updated_at, updated_by, version
FROM legacy_loyalty_rule_documents
WHERE deleted_at IS NULL
ON CONFLICT DO NOTHING;

INSERT INTO loyalty_tiers (
    id, ikal_company_id, code, name_en, name_ar, threshold_points, status,
    created_at, created_by, updated_at, updated_by, version)
SELECT id, ikal_company_id, code, name_en, name_ar,
       COALESCE((attributes->>'threshold')::bigint, 0),
       CASE WHEN status = 'INACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END,
       created_at, created_by, updated_at, updated_by, version
FROM legacy_loyalty_tier_documents
WHERE deleted_at IS NULL
ON CONFLICT DO NOTHING;

INSERT INTO loyalty_transactions (
    ikal_company_id, account_id, transaction_type, points, source_type,
    source_id, reason, audit_reference, occurred_at)
SELECT account.ikal_company_id, account.id, 'OPENING_BALANCE',
       account.points_balance, 'MIGRATION', account.id::text,
       'V216 opening balance', 'V216', now()
FROM customer_loyalty_accounts account
WHERE account.points_balance > 0;

INSERT INTO wallet_accounts (ikal_company_id, customer_id, currency)
SELECT customer.ikal_company_id, customer.id, company.default_currency
FROM customers customer
JOIN ikal_companies company ON company.id = customer.ikal_company_id
WHERE customer.deleted_at IS NULL
ON CONFLICT DO NOTHING;

CREATE OR REPLACE FUNCTION protect_loyalty_wallet_ledger() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
  RAISE EXCEPTION '% is append-only', TG_TABLE_NAME;
END;
$$;
CREATE TRIGGER trg_loyalty_transactions_append_only
  BEFORE UPDATE OR DELETE OR TRUNCATE ON loyalty_transactions
  FOR EACH STATEMENT EXECUTE FUNCTION protect_loyalty_wallet_ledger();
CREATE TRIGGER trg_loyalty_point_allocations_append_only
  BEFORE UPDATE OR DELETE OR TRUNCATE ON loyalty_point_allocations
  FOR EACH STATEMENT EXECUTE FUNCTION protect_loyalty_wallet_ledger();
CREATE TRIGGER trg_wallet_transactions_append_only
  BEFORE UPDATE OR DELETE OR TRUNCATE ON wallet_transactions
  FOR EACH STATEMENT EXECUTE FUNCTION protect_loyalty_wallet_ledger();
