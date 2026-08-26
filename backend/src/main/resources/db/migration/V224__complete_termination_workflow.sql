ALTER TABLE termination_cases
    ADD COLUMN access_timing VARCHAR(30) NOT NULL DEFAULT 'AT_EFFECTIVE_DATE',
    ADD COLUMN assignments_closed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN documents_reviewed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN assets_returned BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN open_requests_resolved BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN final_calculation_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    ADD COLUMN final_calculation_currency VARCHAR(3) NOT NULL DEFAULT 'SAR',
    ADD COLUMN revocation_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN revoked_sessions INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN revoked_at TIMESTAMPTZ;

-- Preserve the already-seeded workflow scenarios: their legacy creation implied
-- that these checks had been completed before approval was exposed.
UPDATE termination_cases
SET assignments_closed = TRUE,
    documents_reviewed = TRUE,
    assets_returned = TRUE,
    open_requests_resolved = TRUE
WHERE assignments_closed IS NOT TRUE
   OR documents_reviewed IS NOT TRUE
   OR assets_returned IS NOT TRUE
   OR open_requests_resolved IS NOT TRUE;

ALTER TABLE termination_cases
    ADD CONSTRAINT ck_termination_access_timing
        CHECK (access_timing IN ('IMMEDIATE', 'AT_EFFECTIVE_DATE')),
    ADD CONSTRAINT ck_termination_revocation_status
        CHECK (revocation_status IN ('PENDING', 'SCHEDULED', 'COMPLETED', 'NOT_REQUIRED', 'FAILED')),
    ADD CONSTRAINT ck_termination_final_calculation
        CHECK (final_calculation_amount >= 0 AND final_calculation_currency ~ '^[A-Z]{3}$'),
    ADD CONSTRAINT ck_termination_revocation_count CHECK (revoked_sessions >= 0);

CREATE INDEX ix_active_termination_per_employee
    ON termination_cases(ikal_company_id, employee_id, status)
    WHERE deleted_at IS NULL AND status IN ('DRAFT', 'APPROVED');
