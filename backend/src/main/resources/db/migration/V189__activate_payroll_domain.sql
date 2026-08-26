-- Dedicated payroll aggregates replacing management_documents (KB 61.31).
CREATE TABLE salary_profiles (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
 employee_id UUID NOT NULL REFERENCES employees(id), currency VARCHAR(3) NOT NULL,
 base_salary NUMERIC(19,4) NOT NULL, allowances NUMERIC(19,4) NOT NULL DEFAULT 0,
 deductions NUMERIC(19,4) NOT NULL DEFAULT 0, effective_from DATE NOT NULL, effective_to DATE,
 status VARCHAR(20) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_salary_profile_amounts CHECK (base_salary >= 0 AND allowances >= 0 AND deductions >= 0),
 CONSTRAINT ck_salary_profile_dates CHECK (effective_to IS NULL OR effective_to >= effective_from),
 CONSTRAINT ck_salary_profile_status CHECK (status IN ('FUTURE','ACTIVE','ENDED')),
 CONSTRAINT ck_salary_profile_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_salary_profiles_employee_effective ON salary_profiles(employee_id,effective_from DESC) WHERE deleted_at IS NULL;

CREATE TABLE payroll_runs (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
 legal_entity_id UUID NOT NULL REFERENCES legal_entities(id), period_start DATE NOT NULL, period_end DATE NOT NULL, currency VARCHAR(3) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'DRAFT', gross_total NUMERIC(19,4) NOT NULL DEFAULT 0,
 deduction_total NUMERIC(19,4) NOT NULL DEFAULT 0, net_total NUMERIC(19,4) NOT NULL DEFAULT 0,
 prepared_by UUID NOT NULL, calculated_by UUID, calculated_at TIMESTAMPTZ, submitted_by UUID, submitted_at TIMESTAMPTZ,
 approved_by UUID, approved_at TIMESTAMPTZ, posted_by UUID, posted_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_payroll_run_period CHECK (period_end >= period_start),
 CONSTRAINT ck_payroll_run_totals CHECK (gross_total >= 0 AND deduction_total >= 0 AND net_total >= 0 AND net_total = gross_total - deduction_total),
 CONSTRAINT ck_payroll_run_status CHECK (status IN ('DRAFT','CALCULATED','SUBMITTED','APPROVED','POSTED')),
 CONSTRAINT ck_payroll_run_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE UNIQUE INDEX uq_payroll_run_period ON payroll_runs(ikal_company_id,legal_entity_id,period_start,period_end) WHERE deleted_at IS NULL;

CREATE TABLE payroll_run_lines (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
 payroll_run_id UUID NOT NULL REFERENCES payroll_runs(id), employee_id UUID NOT NULL REFERENCES employees(id),
 salary_profile_id UUID NOT NULL REFERENCES salary_profiles(id), earnings NUMERIC(19,4) NOT NULL,
 deductions NUMERIC(19,4) NOT NULL, net_amount NUMERIC(19,4) NOT NULL, details_json JSONB NOT NULL DEFAULT '{}'::jsonb,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT uq_payroll_line_employee UNIQUE(payroll_run_id,employee_id),
 CONSTRAINT ck_payroll_line_amounts CHECK (earnings >= 0 AND deductions >= 0 AND net_amount = earnings - deductions),
 CONSTRAINT ck_payroll_line_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE advance_payment_requests (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
 employee_id UUID NOT NULL REFERENCES employees(id), amount NUMERIC(19,4) NOT NULL, currency VARCHAR(3) NOT NULL,
 reason VARCHAR(1000) NOT NULL, repayment_months INTEGER NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 requested_by UUID NOT NULL, approved_by UUID, approved_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_advance_amount CHECK (amount > 0 AND repayment_months > 0),
 CONSTRAINT ck_advance_status CHECK (status IN ('PENDING','APPROVED','REJECTED','PAID')),
 CONSTRAINT ck_advance_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE end_of_service_calculations (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
 employee_id UUID NOT NULL REFERENCES employees(id), salary_profile_id UUID NOT NULL REFERENCES salary_profiles(id),
 service_start DATE NOT NULL, service_end DATE NOT NULL, service_days BIGINT NOT NULL,
 base_salary NUMERIC(19,4) NOT NULL, result_amount NUMERIC(19,4) NOT NULL, currency VARCHAR(3) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'CALCULATED', calculated_by UUID NOT NULL, calculated_at TIMESTAMPTZ NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_eos_dates CHECK (service_end >= service_start AND service_days >= 0),
 CONSTRAINT ck_eos_amounts CHECK (base_salary >= 0 AND result_amount >= 0),
 CONSTRAINT ck_eos_status CHECK (status IN ('CALCULATED','APPROVED','PAID','VOID')),
 CONSTRAINT ck_eos_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE payroll_command_receipts (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
 idempotency_key VARCHAR(128) NOT NULL, operation VARCHAR(100) NOT NULL, request_fingerprint VARCHAR(128) NOT NULL,
 resource_id UUID NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 CONSTRAINT uq_payroll_command_key UNIQUE(ikal_company_id,idempotency_key)
);
