-- SKB v3 section 25.1: sensitive, company-scoped basic employee records.
CREATE TABLE employees (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID REFERENCES legal_entities(id),
    brand_id UUID REFERENCES brands(id),
    employee_number VARCHAR(100) NOT NULL,
    full_name_en VARCHAR(255) NOT NULL,
    full_name_ar VARCHAR(255) NOT NULL,
    phone VARCHAR(50) NOT NULL,
    email VARCHAR(255),
    hire_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_employees_status CHECK
        (status IN ('ACTIVE','ON_LEAVE','SUSPENDED','TERMINATED')),
    CONSTRAINT ck_employees_number_not_blank CHECK (btrim(employee_number) <> ''),
    CONSTRAINT ck_employees_name_en_not_blank CHECK (btrim(full_name_en) <> ''),
    CONSTRAINT ck_employees_name_ar_not_blank CHECK (btrim(full_name_ar) <> ''),
    CONSTRAINT ck_employees_phone_not_blank CHECK (btrim(phone) <> ''),
    CONSTRAINT ck_employees_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_employees_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_employees_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_employees_company_status
    ON employees (ikal_company_id, status) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX uq_employees_company_number_active
    ON employees (ikal_company_id, lower(employee_number)) WHERE deleted_at IS NULL;
CREATE INDEX ix_employees_legal_entity
    ON employees (legal_entity_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_employees_brand
    ON employees (brand_id) WHERE deleted_at IS NULL;
