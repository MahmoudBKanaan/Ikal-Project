-- IFM-33: complete payroll workflows, exact four-decimal source posting,
-- advance recovery, and database-level posted immutability.

DROP VIEW IF EXISTS general_ledger_entries;
ALTER TABLE journal_entries
    ALTER COLUMN total_debit TYPE NUMERIC(19,4),
    ALTER COLUMN total_credit TYPE NUMERIC(19,4);
ALTER TABLE journal_lines
    ALTER COLUMN debit TYPE NUMERIC(19,4),
    ALTER COLUMN credit TYPE NUMERIC(19,4);

CREATE VIEW general_ledger_entries AS
SELECT line.ikal_company_id, entry.legal_entity_id, entry.id AS journal_entry_id,
       entry.entry_number, entry.entry_date, entry.posted_at, entry.status AS journal_status,
       line.id AS journal_line_id, line.line_number, line.account_id, account.code AS account_code,
       account.name_en AS account_name_en, account.name_ar AS account_name_ar,
       line.description, line.debit, line.credit, line.currency, line.dimensions_json,
       SUM(line.debit - line.credit) OVER (
           PARTITION BY line.ikal_company_id, entry.legal_entity_id, line.account_id, line.currency
           ORDER BY entry.entry_date, entry.posted_at, entry.id, line.line_number
       )::NUMERIC(19,4) AS running_balance
FROM journal_lines line
JOIN journal_entries entry ON entry.id = line.journal_entry_id
JOIN chart_of_accounts account ON account.id = line.account_id
WHERE entry.status IN ('POSTED','REVERSED') AND line.deleted_at IS NULL;

CREATE OR REPLACE FUNCTION enforce_journal_posting() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE line_count BIGINT; debit_sum NUMERIC(19,4); credit_sum NUMERIC(19,4);
        invalid_lines BIGINT; period_open BOOLEAN;
BEGIN
    IF NEW.status = 'POSTED' AND OLD.status = 'DRAFT' THEN
        SELECT count(*), COALESCE(sum(debit),0), COALESCE(sum(credit),0),
               count(*) FILTER (WHERE currency <> NEW.currency OR deleted_at IS NOT NULL)
          INTO line_count, debit_sum, credit_sum, invalid_lines
          FROM journal_lines WHERE journal_entry_id = NEW.id;
        SELECT status = 'OPEN' AND NEW.entry_date BETWEEN start_date AND end_date
          INTO period_open FROM accounting_periods WHERE id = NEW.accounting_period_id;
        IF line_count < 2 OR debit_sum <= 0 OR debit_sum <> credit_sum OR invalid_lines <> 0
           OR NEW.total_debit <> debit_sum OR NEW.total_credit <> credit_sum
           OR NOT COALESCE(period_open,false) THEN
            RAISE EXCEPTION 'journal posting requires an open period and balanced valid lines';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

ALTER TABLE payroll_run_lines
    ADD COLUMN salary_deductions NUMERIC(19,4),
    ADD COLUMN advance_deductions NUMERIC(19,4);
UPDATE payroll_run_lines
SET salary_deductions = deductions, advance_deductions = 0
WHERE salary_deductions IS NULL OR advance_deductions IS NULL;
ALTER TABLE payroll_run_lines
    ALTER COLUMN salary_deductions SET NOT NULL,
    ALTER COLUMN advance_deductions SET NOT NULL;
ALTER TABLE payroll_run_lines ADD CONSTRAINT ck_payroll_line_deduction_components
    CHECK (salary_deductions >= 0 AND advance_deductions >= 0
           AND deductions = salary_deductions + advance_deductions);

CREATE TABLE payroll_advance_repayments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    advance_id UUID NOT NULL REFERENCES advance_payment_requests(id),
    payroll_run_id UUID NOT NULL REFERENCES payroll_runs(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    amount NUMERIC(19,4) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_payroll_advance_repayment UNIQUE(advance_id,payroll_run_id),
    CONSTRAINT ck_payroll_advance_repayment_amount CHECK(amount > 0),
    CONSTRAINT ck_payroll_advance_repayment_deleted_pair
        CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_payroll_advance_repayments_run
    ON payroll_advance_repayments(ikal_company_id,payroll_run_id);

ALTER TABLE payroll_runs ADD COLUMN journal_entry_id UUID REFERENCES journal_entries(id);
CREATE UNIQUE INDEX uq_payroll_run_journal_entry
    ON payroll_runs(journal_entry_id) WHERE journal_entry_id IS NOT NULL;
ALTER TABLE payroll_runs ADD CONSTRAINT ck_posted_payroll_has_journal
    CHECK (status <> 'POSTED' OR journal_entry_id IS NOT NULL) NOT VALID;
CREATE UNIQUE INDEX uq_journal_payroll_source
    ON journal_entries(ikal_company_id,source_type,source_id)
    WHERE source_type='PAYROLL_RUN' AND source_id IS NOT NULL AND deleted_at IS NULL;

INSERT INTO chart_of_accounts
    (id, ikal_company_id, legal_entity_id, code, name_en, name_ar,
     account_type, status, created_at, updated_at, version)
SELECT uuid_generate_v5(uuid_ns_url(),'ikal:payroll-account:'||legal.id||':PAYROLL_EXPENSE'),
       legal.ikal_company_id, legal.id, 'PAYROLL_EXPENSE',
       'Payroll expense', 'مصروف الرواتب', 'EXPENSE', 'ACTIVE', now(), now(), 0
FROM legal_entities legal
WHERE legal.deleted_at IS NULL
ON CONFLICT (legal_entity_id,code) DO NOTHING;

INSERT INTO chart_of_accounts
    (id, ikal_company_id, legal_entity_id, code, name_en, name_ar,
     account_type, status, created_at, updated_at, version)
SELECT uuid_generate_v5(uuid_ns_url(),'ikal:payroll-account:'||legal.id||':PAYROLL_PAYABLE'),
       legal.ikal_company_id, legal.id, 'PAYROLL_PAYABLE',
       'Payroll payable', 'رواتب مستحقة', 'LIABILITY', 'ACTIVE', now(), now(), 0
FROM legal_entities legal
WHERE legal.deleted_at IS NULL
ON CONFLICT (legal_entity_id,code) DO NOTHING;

INSERT INTO chart_of_accounts
    (id, ikal_company_id, legal_entity_id, code, name_en, name_ar,
     account_type, status, created_at, updated_at, version)
SELECT uuid_generate_v5(uuid_ns_url(),'ikal:payroll-account:'||legal.id||':PAYROLL_DEDUCTIONS_PAYABLE'),
       legal.ikal_company_id, legal.id, 'PAYROLL_DEDUCTIONS_PAYABLE',
       'Payroll deductions payable', 'استقطاعات رواتب مستحقة',
       'LIABILITY', 'ACTIVE', now(), now(), 0
FROM legal_entities legal
WHERE legal.deleted_at IS NULL
ON CONFLICT (legal_entity_id,code) DO NOTHING;

CREATE OR REPLACE FUNCTION protect_payroll_run_posting() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP='DELETE' AND OLD.status='POSTED' THEN
        RAISE EXCEPTION 'posted payroll is immutable; reverse its accounting journal and create a correction run';
    END IF;
    IF TG_OP='UPDATE' AND OLD.status='POSTED' AND NEW IS DISTINCT FROM OLD THEN
        RAISE EXCEPTION 'posted payroll is immutable; reverse its accounting journal and create a correction run';
    END IF;
    RETURN CASE WHEN TG_OP='DELETE' THEN OLD ELSE NEW END;
END;
$$;
CREATE TRIGGER trg_payroll_run_posted_immutable
    BEFORE UPDATE OR DELETE ON payroll_runs
    FOR EACH ROW EXECUTE FUNCTION protect_payroll_run_posting();

CREATE OR REPLACE FUNCTION protect_payroll_run_children() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE run_status VARCHAR(20); target_run_id UUID;
BEGIN
    target_run_id := CASE WHEN TG_OP='DELETE' THEN OLD.payroll_run_id ELSE NEW.payroll_run_id END;
    SELECT status INTO run_status FROM payroll_runs WHERE id=target_run_id;
    IF run_status IN ('SUBMITTED','APPROVED','POSTED') THEN
        RAISE EXCEPTION 'submitted, approved, and posted payroll details are immutable';
    END IF;
    RETURN CASE WHEN TG_OP='DELETE' THEN OLD ELSE NEW END;
END;
$$;
CREATE TRIGGER trg_payroll_lines_immutable
    BEFORE INSERT OR UPDATE OR DELETE ON payroll_run_lines
    FOR EACH ROW EXECUTE FUNCTION protect_payroll_run_children();
CREATE TRIGGER trg_payroll_repayments_immutable
    BEFORE INSERT OR UPDATE OR DELETE ON payroll_advance_repayments
    FOR EACH ROW EXECUTE FUNCTION protect_payroll_run_children();
