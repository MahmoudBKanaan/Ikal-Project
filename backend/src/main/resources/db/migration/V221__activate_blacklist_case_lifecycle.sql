-- IFM-16 / KB BlacklistCase: scoped, evidenced, expiring restriction cases.
ALTER TABLE customer_blacklist_records
    ADD COLUMN scope_type VARCHAR(32), ADD COLUMN scope_id UUID,
    ADD COLUMN reason_code VARCHAR(50), ADD COLUMN evidence VARCHAR(4000),
    ADD COLUMN starts_at TIMESTAMPTZ, ADD COLUMN ends_at TIMESTAMPTZ,
    ADD COLUMN reviewer_id UUID REFERENCES app_users (id);

UPDATE customer_blacklist_records AS record SET
    scope_type = 'IKAL_COMPANY', scope_id = customer.ikal_company_id,
    reason_code = 'OTHER', evidence = record.reason, starts_at = record.created_at,
    reviewer_id = CASE WHEN record.status IN ('ACTIVE', 'LIFTED') THEN record.created_by ELSE NULL END
FROM customers AS customer WHERE customer.id = record.customer_id;

ALTER TABLE customer_blacklist_records
    ALTER COLUMN scope_type SET NOT NULL, ALTER COLUMN scope_id SET NOT NULL,
    ALTER COLUMN reason_code SET NOT NULL, ALTER COLUMN evidence SET NOT NULL;
ALTER TABLE customer_blacklist_records DROP CONSTRAINT ck_customer_blacklist_status_valid;
ALTER TABLE customer_blacklist_records ADD CONSTRAINT ck_customer_blacklist_status_valid
    CHECK (status IN ('DRAFT', 'ACTIVE', 'EXPIRED', 'LIFTED'));
ALTER TABLE customer_blacklist_records
    ADD CONSTRAINT ck_customer_blacklist_scope_type_valid CHECK (scope_type IN
        ('IKAL_COMPANY','LEGAL_ENTITY','BRAND','OUTLET','KITCHEN','DEPARTMENT','SALES_CHANNEL')),
    ADD CONSTRAINT ck_customer_blacklist_reason_code_valid CHECK
        (reason_code IN ('FRAUD','ABUSE','PAYMENT','POLICY','OTHER')),
    ADD CONSTRAINT ck_customer_blacklist_reason_code_not_blank CHECK (btrim(reason_code) <> ''),
    ADD CONSTRAINT ck_customer_blacklist_evidence_not_blank CHECK (btrim(evidence) <> ''),
    ADD CONSTRAINT ck_customer_blacklist_evidence_no_control_chars CHECK (evidence !~ '[[:cntrl:]]'),
    ADD CONSTRAINT ck_customer_blacklist_validity_order
        CHECK (ends_at IS NULL OR starts_at IS NULL OR ends_at > starts_at);
DROP INDEX IF EXISTS uq_customer_blacklist_one_active;
CREATE UNIQUE INDEX uq_customer_blacklist_one_active
    ON customer_blacklist_records (customer_id, scope_type, scope_id)
    WHERE status = 'ACTIVE' AND deleted_at IS NULL;
CREATE INDEX ix_customer_blacklist_scope_status
    ON customer_blacklist_records (scope_type, scope_id, status, created_at DESC)
    WHERE deleted_at IS NULL;
