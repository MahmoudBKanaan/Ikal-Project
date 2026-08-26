-- KB §29 Department (companyId, parentId, code, names, status; hierarchical, no cycles)
-- and CostCenter (companyId/legalEntityId, code, names, status).

ALTER TABLE departments
    ADD COLUMN IF NOT EXISTS parent_id UUID REFERENCES departments (id);

ALTER TABLE departments
    ADD COLUMN IF NOT EXISTS code VARCHAR(100);

UPDATE departments
SET code = 'dept-' || replace(id::text, '-', '')
WHERE code IS NULL OR btrim(code) = '';

ALTER TABLE departments
    ALTER COLUMN code SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_code_not_blank'
    ) THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_code_not_blank CHECK (btrim(code) <> '');
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_parent_not_self'
    ) THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_parent_not_self CHECK (parent_id IS DISTINCT FROM id);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_departments_status_values'
    ) THEN
        ALTER TABLE departments
            ADD CONSTRAINT ck_departments_status_values CHECK (status IN ('ACTIVE', 'INACTIVE'));
    END IF;
END
$$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_departments_company_code_active
    ON departments (ikal_company_id, lower(code))
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS ix_departments_parent_id ON departments (parent_id);

ALTER TABLE cost_centers
    ADD COLUMN IF NOT EXISTS ikal_company_id UUID REFERENCES ikal_companies (id);

UPDATE cost_centers cc
SET ikal_company_id = le.ikal_company_id
FROM legal_entities le
WHERE le.id = cc.legal_entity_id
  AND cc.ikal_company_id IS NULL;

ALTER TABLE cost_centers
    ALTER COLUMN ikal_company_id SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_cost_centers_status_values'
    ) THEN
        ALTER TABLE cost_centers
            ADD CONSTRAINT ck_cost_centers_status_values CHECK (status IN ('ACTIVE', 'INACTIVE'));
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS ix_cost_centers_ikal_company_id ON cost_centers (ikal_company_id);
