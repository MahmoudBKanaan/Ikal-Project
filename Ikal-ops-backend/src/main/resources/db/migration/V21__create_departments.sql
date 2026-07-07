CREATE TABLE departments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_departments_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_departments_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_departments_status_not_blank CHECK (btrim(status) <> ''),
    CONSTRAINT ck_departments_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_departments_deleted_by_requires_deleted_at CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_departments_deleted_at_requires_deleted_by CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_departments_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_departments_ikal_company_id ON departments (ikal_company_id);
CREATE INDEX ix_departments_legal_entity_id ON departments (legal_entity_id);
CREATE INDEX ix_departments_brand_id ON departments (brand_id);
CREATE INDEX ix_departments_status ON departments (status);
CREATE INDEX ix_departments_deleted_at ON departments (deleted_at);
