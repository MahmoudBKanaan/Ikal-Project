CREATE TABLE waste_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    storage_location_id UUID NOT NULL REFERENCES storage_locations(id),
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    inventory_lot_id UUID REFERENCES inventory_lots(id),
    quantity NUMERIC(19,4) NOT NULL,
    reason_code VARCHAR(100) NOT NULL,
    reason_notes VARCHAR(2000),
    unit_cost NUMERIC(19,4) NOT NULL,
    total_cost NUMERIC(19,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    evidence_file_id UUID REFERENCES file_assets(id),
    occurred_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    approved_by UUID, approved_at TIMESTAMPTZ,
    rejected_by UUID, rejected_at TIMESTAMPTZ, rejection_reason VARCHAR(1000),
    stock_movement_id UUID UNIQUE REFERENCES stock_movements(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_waste_event_quantity CHECK (quantity > 0),
    CONSTRAINT ck_waste_event_cost CHECK (unit_cost >= 0 AND total_cost = round(quantity * unit_cost, 2)),
    CONSTRAINT ck_waste_event_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_waste_event_status CHECK (status IN ('DRAFT','APPROVED','REJECTED')),
    CONSTRAINT ck_waste_event_decision CHECK (
        (status = 'DRAFT' AND approved_by IS NULL AND approved_at IS NULL AND rejected_by IS NULL AND rejected_at IS NULL AND rejection_reason IS NULL AND stock_movement_id IS NULL)
        OR (status = 'APPROVED' AND approved_by IS NOT NULL AND approved_at IS NOT NULL AND rejected_by IS NULL AND rejected_at IS NULL AND rejection_reason IS NULL AND stock_movement_id IS NOT NULL)
        OR (status = 'REJECTED' AND approved_by IS NULL AND approved_at IS NULL AND rejected_by IS NOT NULL AND rejected_at IS NOT NULL AND rejection_reason IS NOT NULL AND stock_movement_id IS NULL)
    ),
    CONSTRAINT ck_waste_event_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE INDEX ix_waste_events_scope_status
    ON waste_events(ikal_company_id, storage_location_id, status, occurred_at DESC);

CREATE TABLE waste_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_waste_command_key UNIQUE (ikal_company_id, idempotency_key)
);
