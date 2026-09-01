CREATE TABLE customer_thermal_bill_jobs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_error VARCHAR(500),
    printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_customer_thermal_bill_jobs_order UNIQUE (order_id),
    CONSTRAINT ck_customer_thermal_bill_jobs_status CHECK (
        status IN ('PENDING', 'PRINTED', 'FAILED')),
    CONSTRAINT ck_customer_thermal_bill_jobs_attempts CHECK (attempt_count >= 0),
    CONSTRAINT ck_customer_thermal_bill_jobs_payload CHECK (
        length(payload) BETWEEN 1 AND 65535)
);

CREATE INDEX ix_customer_thermal_bill_jobs_dispatch
    ON customer_thermal_bill_jobs (status, next_attempt_at)
    WHERE status IN ('PENDING', 'FAILED');

CREATE INDEX ix_customer_thermal_bill_jobs_outlet
    ON customer_thermal_bill_jobs (ikal_company_id, outlet_id, created_at DESC);
