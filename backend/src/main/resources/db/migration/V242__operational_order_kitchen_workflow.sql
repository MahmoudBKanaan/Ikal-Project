ALTER TABLE orders
    ADD COLUMN preparation_started_at TIMESTAMPTZ,
    ADD COLUMN preparation_due_at TIMESTAMPTZ,
    ADD COLUMN preparation_duration_minutes INTEGER;

ALTER TABLE orders
    ADD CONSTRAINT ck_orders_preparation_schedule CHECK (
        (preparation_started_at IS NULL AND preparation_due_at IS NULL
            AND preparation_duration_minutes IS NULL)
        OR
        (preparation_started_at IS NOT NULL AND preparation_due_at IS NOT NULL
            AND preparation_duration_minutes IS NOT NULL
            AND preparation_duration_minutes >= 0
            AND preparation_due_at = preparation_started_at
                + make_interval(mins => preparation_duration_minutes))
    );

CREATE INDEX ix_orders_preparation_due
    ON orders (preparation_due_at)
    WHERE status = 'PREPARING' AND deleted_at IS NULL;

CREATE TABLE outlet_kitchen_printer_settings (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    display_name VARCHAR(120) NOT NULL,
    host VARCHAR(253) NOT NULL,
    port INTEGER NOT NULL DEFAULT 9100,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_outlet_kitchen_printer_settings_outlet UNIQUE (outlet_id),
    CONSTRAINT ck_outlet_kitchen_printer_port CHECK (port BETWEEN 1 AND 65535),
    CONSTRAINT ck_outlet_kitchen_printer_host CHECK (
        host ~ '^[A-Za-z0-9][A-Za-z0-9.-]{0,252}$'),
    CONSTRAINT ck_outlet_kitchen_printer_version CHECK (version >= 0)
);

CREATE INDEX ix_outlet_kitchen_printer_settings_company
    ON outlet_kitchen_printer_settings (ikal_company_id, outlet_id)
    WHERE deleted_at IS NULL;

CREATE TABLE kitchen_print_jobs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    printer_setting_id UUID NOT NULL REFERENCES outlet_kitchen_printer_settings(id),
    printer_host VARCHAR(253) NOT NULL,
    printer_port INTEGER NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_error VARCHAR(500),
    printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_kitchen_print_jobs_order UNIQUE (order_id),
    CONSTRAINT ck_kitchen_print_jobs_status CHECK (
        status IN ('PENDING', 'PRINTED', 'FAILED')),
    CONSTRAINT ck_kitchen_print_jobs_attempts CHECK (attempt_count >= 0),
    CONSTRAINT ck_kitchen_print_jobs_port CHECK (printer_port BETWEEN 1 AND 65535),
    CONSTRAINT ck_kitchen_print_jobs_payload CHECK (length(payload) BETWEEN 1 AND 65535)
);

CREATE INDEX ix_kitchen_print_jobs_dispatch
    ON kitchen_print_jobs (status, next_attempt_at)
    WHERE status IN ('PENDING', 'FAILED');
