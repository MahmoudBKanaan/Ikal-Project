CREATE TABLE chart_of_accounts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    parent_account_id UUID REFERENCES chart_of_accounts(id),
    code VARCHAR(100) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_chart_account_code UNIQUE (legal_entity_id, code),
    CONSTRAINT ck_chart_account_type CHECK (account_type IN ('ASSET','LIABILITY','EQUITY','REVENUE','EXPENSE')),
    CONSTRAINT ck_chart_account_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_chart_account_not_self_parent CHECK (parent_account_id IS NULL OR parent_account_id <> id),
    CONSTRAINT ck_chart_account_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE accounting_periods (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    code VARCHAR(30) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    closed_by UUID, closed_at TIMESTAMPTZ,
    reopened_by UUID, reopened_at TIMESTAMPTZ, reopen_reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_accounting_period_code UNIQUE (legal_entity_id, code),
    CONSTRAINT ck_accounting_period_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_accounting_period_status CHECK (status IN ('OPEN','CLOSED')),
    CONSTRAINT ck_accounting_period_close CHECK ((status = 'OPEN') OR (closed_by IS NOT NULL AND closed_at IS NOT NULL)),
    CONSTRAINT ck_accounting_period_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE journal_entries (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    accounting_period_id UUID NOT NULL REFERENCES accounting_periods(id),
    entry_number VARCHAR(100) NOT NULL,
    entry_date DATE NOT NULL,
    currency VARCHAR(3) NOT NULL,
    source_type VARCHAR(80) NOT NULL,
    source_id UUID,
    reference VARCHAR(255),
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_debit NUMERIC(19,2) NOT NULL DEFAULT 0,
    total_credit NUMERIC(19,2) NOT NULL DEFAULT 0,
    posted_by UUID, posted_at TIMESTAMPTZ,
    reversal_of_journal_id UUID UNIQUE REFERENCES journal_entries(id),
    reversed_by_journal_id UUID UNIQUE REFERENCES journal_entries(id),
    reversal_reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_journal_entry_number UNIQUE (legal_entity_id, entry_number),
    CONSTRAINT ck_journal_entry_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_journal_entry_status CHECK (status IN ('DRAFT','POSTED','REVERSED')),
    CONSTRAINT ck_journal_entry_totals CHECK (total_debit >= 0 AND total_credit >= 0 AND total_debit = total_credit),
    CONSTRAINT ck_journal_entry_posting CHECK (
        (status = 'DRAFT' AND posted_by IS NULL AND posted_at IS NULL AND reversed_by_journal_id IS NULL)
        OR (status = 'POSTED' AND posted_by IS NOT NULL AND posted_at IS NOT NULL AND reversed_by_journal_id IS NULL)
        OR (status = 'REVERSED' AND posted_by IS NOT NULL AND posted_at IS NOT NULL AND reversed_by_journal_id IS NOT NULL AND reversal_reason IS NOT NULL)
    ),
    CONSTRAINT ck_journal_entry_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE journal_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    journal_entry_id UUID NOT NULL REFERENCES journal_entries(id),
    account_id UUID NOT NULL REFERENCES chart_of_accounts(id),
    line_number INTEGER NOT NULL,
    description VARCHAR(1000),
    debit NUMERIC(19,2) NOT NULL DEFAULT 0,
    credit NUMERIC(19,2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL,
    dimensions_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_journal_line_number UNIQUE (journal_entry_id, line_number),
    CONSTRAINT ck_journal_line_side CHECK ((debit > 0 AND credit = 0) OR (credit > 0 AND debit = 0)),
    CONSTRAINT ck_journal_line_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_journal_line_dimensions CHECK (dimensions_json IS NULL OR jsonb_typeof(dimensions_json::jsonb) = 'object'),
    CONSTRAINT ck_journal_line_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE OR REPLACE FUNCTION enforce_journal_posting() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE line_count BIGINT; debit_sum NUMERIC(19,2); credit_sum NUMERIC(19,2); invalid_lines BIGINT; period_open BOOLEAN;
BEGIN
    IF NEW.status = 'POSTED' AND OLD.status = 'DRAFT' THEN
        SELECT count(*), COALESCE(sum(debit),0), COALESCE(sum(credit),0),
               count(*) FILTER (WHERE currency <> NEW.currency OR deleted_at IS NOT NULL)
          INTO line_count, debit_sum, credit_sum, invalid_lines
          FROM journal_lines WHERE journal_entry_id = NEW.id;
        SELECT status = 'OPEN' AND NEW.entry_date BETWEEN start_date AND end_date
          INTO period_open FROM accounting_periods WHERE id = NEW.accounting_period_id;
        IF line_count < 2 OR debit_sum <= 0 OR debit_sum <> credit_sum OR invalid_lines <> 0
           OR NEW.total_debit <> debit_sum OR NEW.total_credit <> credit_sum OR NOT COALESCE(period_open,false) THEN
            RAISE EXCEPTION 'journal posting requires an open period and balanced valid lines';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_journal_enforce_posting BEFORE UPDATE ON journal_entries
    FOR EACH ROW EXECUTE FUNCTION enforce_journal_posting();

CREATE OR REPLACE FUNCTION protect_posted_journal() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'TRUNCATE' THEN RAISE EXCEPTION 'posted journals are immutable'; END IF;
    IF TG_OP = 'DELETE' THEN
        IF OLD.status <> 'DRAFT' THEN RAISE EXCEPTION 'posted journals are immutable'; END IF;
        RETURN OLD;
    END IF;
    IF OLD.status IN ('POSTED','REVERSED') THEN
        IF OLD.status = 'POSTED' AND NEW.status = 'REVERSED'
           AND NEW.reversed_by_journal_id IS NOT NULL AND NEW.reversal_reason IS NOT NULL
           AND NEW.legal_entity_id = OLD.legal_entity_id AND NEW.accounting_period_id = OLD.accounting_period_id
           AND NEW.entry_number = OLD.entry_number AND NEW.entry_date = OLD.entry_date AND NEW.currency = OLD.currency
           AND NEW.source_type = OLD.source_type AND NEW.source_id IS NOT DISTINCT FROM OLD.source_id
           AND NEW.reference IS NOT DISTINCT FROM OLD.reference AND NEW.description = OLD.description
           AND NEW.total_debit = OLD.total_debit AND NEW.total_credit = OLD.total_credit
           AND NEW.posted_by = OLD.posted_by AND NEW.posted_at = OLD.posted_at THEN RETURN NEW;
        END IF;
        RAISE EXCEPTION 'posted journals are immutable; create a reversal';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_journal_posted_immutable BEFORE UPDATE OR DELETE ON journal_entries
    FOR EACH ROW EXECUTE FUNCTION protect_posted_journal();
CREATE TRIGGER trg_journal_no_truncate BEFORE TRUNCATE ON journal_entries
    FOR EACH STATEMENT EXECUTE FUNCTION protect_posted_journal();

CREATE OR REPLACE FUNCTION protect_posted_journal_line() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE journal_status VARCHAR(20);
BEGIN
    IF TG_OP = 'TRUNCATE' THEN RAISE EXCEPTION 'posted journal lines are immutable'; END IF;
    SELECT status INTO journal_status FROM journal_entries WHERE id = COALESCE(NEW.journal_entry_id, OLD.journal_entry_id);
    IF journal_status <> 'DRAFT' THEN RAISE EXCEPTION 'posted journal lines are immutable'; END IF;
    RETURN CASE WHEN TG_OP = 'DELETE' THEN OLD ELSE NEW END;
END;
$$;
CREATE TRIGGER trg_journal_lines_immutable BEFORE UPDATE OR DELETE ON journal_lines
    FOR EACH ROW EXECUTE FUNCTION protect_posted_journal_line();
CREATE TRIGGER trg_journal_lines_no_truncate BEFORE TRUNCATE ON journal_lines
    FOR EACH STATEMENT EXECUTE FUNCTION protect_posted_journal_line();

CREATE VIEW general_ledger_entries AS
SELECT line.ikal_company_id, entry.legal_entity_id, entry.id AS journal_entry_id,
       entry.entry_number, entry.entry_date, entry.posted_at, entry.status AS journal_status,
       line.id AS journal_line_id, line.line_number, line.account_id, account.code AS account_code,
       account.name_en AS account_name_en, account.name_ar AS account_name_ar,
       line.description, line.debit, line.credit, line.currency, line.dimensions_json,
       SUM(line.debit - line.credit) OVER (
           PARTITION BY line.ikal_company_id, entry.legal_entity_id, line.account_id, line.currency
           ORDER BY entry.entry_date, entry.posted_at, entry.id, line.line_number
       )::NUMERIC(19,2) AS running_balance
FROM journal_lines line
JOIN journal_entries entry ON entry.id = line.journal_entry_id
JOIN chart_of_accounts account ON account.id = line.account_id
WHERE entry.status IN ('POSTED','REVERSED') AND line.deleted_at IS NULL;

CREATE TABLE accounting_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL, operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL, resource_id UUID NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_accounting_command_key UNIQUE (ikal_company_id, idempotency_key)
);

CREATE INDEX ix_journal_entries_search ON journal_entries(ikal_company_id, legal_entity_id, entry_date DESC, status);
CREATE INDEX ix_journal_lines_account ON journal_lines(ikal_company_id, account_id);
