-- Dedicated HR aggregates for KB section 61.28 / IFM-31 through IFM-36.
CREATE TABLE employee_assignments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    legal_entity_id UUID, brand_id UUID, outlet_id UUID, department_id UUID,
    position_title_en VARCHAR(255) NOT NULL, position_title_ar VARCHAR(255) NOT NULL,
    start_date DATE NOT NULL, end_date DATE, status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_employee_assignment_status CHECK (status IN ('ACTIVE','ENDED')),
    CONSTRAINT ck_employee_assignment_dates CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_employee_assignment_title CHECK (btrim(position_title_en) <> '' AND btrim(position_title_ar) <> ''),
    CONSTRAINT ck_employee_assignment_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_employee_assignments_employee ON employee_assignments(employee_id, start_date DESC)
    WHERE deleted_at IS NULL;

CREATE TABLE hr_request_messages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    hr_request_id UUID NOT NULL REFERENCES hr_requests(id),
    author_user_id UUID NOT NULL,
    body VARCHAR(4000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_hr_request_message_body CHECK (btrim(body) <> ''),
    CONSTRAINT ck_hr_request_message_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_hr_request_messages_request ON hr_request_messages(hr_request_id, created_at)
    WHERE deleted_at IS NULL;

CREATE TABLE onboarding_cases (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    application_id UUID REFERENCES job_applications(id), employee_id UUID REFERENCES employees(id),
    name_en VARCHAR(255) NOT NULL, name_ar VARCHAR(255) NOT NULL, notes VARCHAR(4000),
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    documents_verified BOOLEAN NOT NULL DEFAULT false,
    access_provisioned BOOLEAN NOT NULL DEFAULT false,
    activated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_onboarding_status CHECK (status IN ('DRAFT','IN_PROGRESS','READY','ACTIVE','CANCELLED')),
    CONSTRAINT ck_onboarding_name CHECK (btrim(name_en) <> '' AND btrim(name_ar) <> ''),
    CONSTRAINT ck_onboarding_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_onboarding_cases_company_status ON onboarding_cases(ikal_company_id, status)
    WHERE deleted_at IS NULL;

CREATE TABLE termination_cases (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    reason_en VARCHAR(1000) NOT NULL, reason_ar VARCHAR(1000) NOT NULL,
    effective_at TIMESTAMPTZ NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    approved_by UUID, approved_at TIMESTAMPTZ, executed_by UUID, executed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_termination_status CHECK (status IN ('DRAFT','APPROVED','EXECUTED','CANCELLED')),
    CONSTRAINT ck_termination_reason CHECK (btrim(reason_en) <> '' AND btrim(reason_ar) <> ''),
    CONSTRAINT ck_termination_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_termination_cases_employee ON termination_cases(employee_id, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE TABLE hr_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL, operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL, resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_hr_command_key UNIQUE (ikal_company_id, idempotency_key)
);
