CREATE TABLE purchasing_suppliers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    code VARCHAR(100) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    contact_name VARCHAR(255),
    contact_email VARCHAR(255),
    contact_phone VARCHAR(50),
    tax_reference VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_purchasing_supplier_code UNIQUE (ikal_company_id, code),
    CONSTRAINT ck_purchasing_supplier_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_purchasing_supplier_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

ALTER TABLE inventory_lots
    ADD CONSTRAINT fk_inventory_lot_supplier
    FOREIGN KEY (supplier_id) REFERENCES purchasing_suppliers(id);

CREATE TABLE purchase_orders (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    supplier_id UUID NOT NULL REFERENCES purchasing_suppliers(id),
    order_number VARCHAR(100) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    currency CHAR(3) NOT NULL,
    subtotal NUMERIC(19,2) NOT NULL DEFAULT 0,
    tax_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    grand_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    order_date DATE NOT NULL,
    expected_date DATE,
    notes VARCHAR(2000),
    submitted_by UUID, submitted_at TIMESTAMPTZ,
    approved_by UUID, approved_at TIMESTAMPTZ,
    canceled_by UUID, canceled_at TIMESTAMPTZ, cancellation_reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_purchase_order_number UNIQUE (ikal_company_id, order_number),
    CONSTRAINT ck_purchase_order_status CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','PARTIALLY_RECEIVED','RECEIVED','CANCELED')),
    CONSTRAINT ck_purchase_order_totals CHECK (subtotal >= 0 AND tax_total >= 0 AND grand_total = subtotal + tax_total),
    CONSTRAINT ck_purchase_order_dates CHECK (expected_date IS NULL OR expected_date >= order_date),
    CONSTRAINT ck_purchase_order_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE purchase_order_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id),
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    line_number INTEGER NOT NULL,
    quantity NUMERIC(19,4) NOT NULL,
    received_quantity NUMERIC(19,4) NOT NULL DEFAULT 0,
    unit_price NUMERIC(19,4) NOT NULL,
    tax_rate NUMERIC(7,4) NOT NULL,
    subtotal NUMERIC(19,2) NOT NULL,
    tax_amount NUMERIC(19,2) NOT NULL,
    total NUMERIC(19,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_purchase_order_line_number UNIQUE (purchase_order_id, line_number),
    CONSTRAINT ck_purchase_order_line_values CHECK (quantity > 0 AND received_quantity >= 0 AND received_quantity <= quantity AND unit_price >= 0 AND tax_rate >= 0),
    CONSTRAINT ck_purchase_order_line_totals CHECK (subtotal >= 0 AND tax_amount >= 0 AND total = subtotal + tax_amount),
    CONSTRAINT ck_purchase_order_line_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE goods_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id),
    storage_location_id UUID NOT NULL REFERENCES storage_locations(id),
    receipt_number VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    supplier_delivery_reference VARCHAR(255),
    received_at TIMESTAMPTZ NOT NULL,
    received_by UUID NOT NULL,
    total_quantity NUMERIC(19,4) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_goods_receipt_number UNIQUE (ikal_company_id, receipt_number),
    CONSTRAINT ck_goods_receipt_status CHECK (status = 'POSTED'),
    CONSTRAINT ck_goods_receipt_quantity CHECK (total_quantity > 0),
    CONSTRAINT ck_goods_receipt_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE goods_receipt_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    goods_receipt_id UUID NOT NULL REFERENCES goods_receipts(id),
    purchase_order_line_id UUID NOT NULL REFERENCES purchase_order_lines(id),
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    inventory_lot_id UUID REFERENCES inventory_lots(id),
    quantity NUMERIC(19,4) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_goods_receipt_po_line UNIQUE (goods_receipt_id, purchase_order_line_id),
    CONSTRAINT ck_goods_receipt_line_quantity CHECK (quantity > 0),
    CONSTRAINT ck_goods_receipt_line_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);

CREATE TABLE purchasing_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_purchasing_command_key UNIQUE (ikal_company_id, idempotency_key)
);

CREATE INDEX ix_purchase_orders_supplier_status ON purchase_orders(ikal_company_id, supplier_id, status);
CREATE INDEX ix_goods_receipts_order ON goods_receipts(ikal_company_id, purchase_order_id, received_at DESC);
