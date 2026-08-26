CREATE TABLE inventory_items (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    product_variant_id UUID NOT NULL REFERENCES product_variants(id),
    code VARCHAR(100) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    base_unit VARCHAR(30) NOT NULL,
    reorder_level NUMERIC(19,4) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_inventory_item_code UNIQUE (ikal_company_id, code),
    CONSTRAINT uq_inventory_item_variant UNIQUE (ikal_company_id, product_variant_id),
    CONSTRAINT ck_inventory_item_reorder CHECK (reorder_level >= 0),
    CONSTRAINT ck_inventory_item_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_inventory_item_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE storage_locations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID REFERENCES outlets(id),
    kitchen_id UUID REFERENCES kitchens(id),
    code VARCHAR(100) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    location_type VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_storage_location_code UNIQUE (ikal_company_id, code),
    CONSTRAINT ck_storage_location_owner CHECK ((outlet_id IS NOT NULL)::int + (kitchen_id IS NOT NULL)::int = 1),
    CONSTRAINT ck_storage_location_type CHECK (location_type IN ('OUTLET_STORE','KITCHEN_STORE','TRANSIT')),
    CONSTRAINT ck_storage_location_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_storage_location_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE inventory_lots (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    lot_number VARCHAR(120) NOT NULL,
    expiry_date DATE,
    supplier_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_inventory_lot_number UNIQUE (ikal_company_id, inventory_item_id, lot_number),
    CONSTRAINT ck_inventory_lot_status CHECK (status IN ('ACTIVE','DEPLETED','EXPIRED','QUARANTINED')),
    CONSTRAINT ck_inventory_lot_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE stock_movements (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    storage_location_id UUID NOT NULL REFERENCES storage_locations(id),
    inventory_lot_id UUID REFERENCES inventory_lots(id),
    movement_type VARCHAR(30) NOT NULL,
    quantity_delta NUMERIC(19,4) NOT NULL,
    source_type VARCHAR(60) NOT NULL,
    source_id UUID,
    transfer_id UUID,
    reason VARCHAR(1000),
    occurred_at TIMESTAMPTZ NOT NULL,
    actor_user_id UUID NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_stock_movement_quantity CHECK (quantity_delta <> 0),
    CONSTRAINT ck_stock_movement_type CHECK (movement_type IN ('ADJUSTMENT','TRANSFER_OUT','TRANSFER_IN','COUNT_RECONCILIATION','RECEIPT','SALE','WASTE')),
    CONSTRAINT uq_stock_movement_command_leg UNIQUE (ikal_company_id, idempotency_key, movement_type, storage_location_id)
);
CREATE INDEX ix_stock_movements_balance ON stock_movements(ikal_company_id, storage_location_id, inventory_item_id, inventory_lot_id);
CREATE INDEX ix_stock_movements_occurred ON stock_movements(ikal_company_id, occurred_at DESC);

CREATE OR REPLACE FUNCTION reject_stock_movement_mutation() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'stock_movements is append-only';
END;
$$;
CREATE TRIGGER trg_stock_movements_append_only
    BEFORE UPDATE OR DELETE ON stock_movements
    FOR EACH ROW EXECUTE FUNCTION reject_stock_movement_mutation();
CREATE TRIGGER trg_stock_movements_no_truncate
    BEFORE TRUNCATE ON stock_movements
    FOR EACH STATEMENT EXECUTE FUNCTION reject_stock_movement_mutation();

CREATE VIEW inventory_balances AS
SELECT ikal_company_id, storage_location_id, inventory_item_id, inventory_lot_id,
       SUM(quantity_delta)::NUMERIC(19,4) AS quantity
FROM stock_movements
GROUP BY ikal_company_id, storage_location_id, inventory_item_id, inventory_lot_id;

CREATE TABLE stock_counts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    storage_location_id UUID NOT NULL REFERENCES storage_locations(id),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    started_by UUID NOT NULL, started_at TIMESTAMPTZ NOT NULL,
    completed_by UUID, completed_at TIMESTAMPTZ,
    variance_total NUMERIC(19,4) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_stock_count_status CHECK (status IN ('OPEN','COMPLETED')),
    CONSTRAINT ck_stock_count_completion CHECK ((status = 'OPEN' AND completed_by IS NULL AND completed_at IS NULL) OR (status = 'COMPLETED' AND completed_by IS NOT NULL AND completed_at IS NOT NULL)),
    CONSTRAINT ck_stock_count_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE UNIQUE INDEX uq_open_stock_count_location ON stock_counts(ikal_company_id, storage_location_id) WHERE status = 'OPEN' AND deleted_at IS NULL;

CREATE TABLE stock_count_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    stock_count_id UUID NOT NULL REFERENCES stock_counts(id),
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    inventory_lot_id UUID REFERENCES inventory_lots(id),
    expected_quantity NUMERIC(19,4) NOT NULL,
    counted_quantity NUMERIC(19,4) NOT NULL,
    variance_quantity NUMERIC(19,4) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_stock_count_line_nonnegative CHECK (expected_quantity >= 0 AND counted_quantity >= 0),
    CONSTRAINT ck_stock_count_line_variance CHECK (variance_quantity = counted_quantity - expected_quantity),
    CONSTRAINT ck_stock_count_line_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE UNIQUE INDEX uq_stock_count_line_key ON stock_count_lines(stock_count_id, inventory_item_id, COALESCE(inventory_lot_id, '00000000-0000-0000-0000-000000000000'::uuid)) WHERE deleted_at IS NULL;

CREATE TABLE inventory_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_inventory_command_key UNIQUE (ikal_company_id, idempotency_key)
);
