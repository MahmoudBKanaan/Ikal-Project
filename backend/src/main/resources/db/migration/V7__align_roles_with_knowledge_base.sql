ALTER TABLE roles
    ADD COLUMN ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id);

ALTER TABLE roles
    DROP CONSTRAINT roles_code_key,
    ADD CONSTRAINT uq_roles_company_code UNIQUE (ikal_company_id, code);

CREATE INDEX ix_roles_ikal_company_id ON roles (ikal_company_id);
