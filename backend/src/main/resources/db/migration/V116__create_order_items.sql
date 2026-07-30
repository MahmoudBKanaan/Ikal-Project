-- SKB 20.2 / 34: immutable order-time item name and price snapshots.
CREATE TABLE order_items (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), order_id UUID NOT NULL REFERENCES orders(id),
 menu_item_id UUID NOT NULL REFERENCES menu_items(id), product_id UUID REFERENCES products(id),
 item_name_snapshot_en VARCHAR(255) NOT NULL, item_name_snapshot_ar VARCHAR(255) NOT NULL,
 quantity INTEGER NOT NULL, unit_price NUMERIC(19,4) NOT NULL, total_price NUMERIC(19,4) NOT NULL,
 status VARCHAR(30) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_order_items_name_en CHECK(btrim(item_name_snapshot_en)<>''),
 CONSTRAINT ck_order_items_name_ar CHECK(btrim(item_name_snapshot_ar)<>''),
 CONSTRAINT ck_order_items_quantity CHECK(quantity BETWEEN 1 AND 999),
 CONSTRAINT ck_order_items_prices CHECK(unit_price>=0 AND total_price>=0),
 CONSTRAINT ck_order_items_total CHECK(total_price=unit_price*quantity),
 CONSTRAINT ck_order_items_status CHECK(status IN('PENDING','CONFIRMED','PREPARING','READY','COMPLETED','CANCELLED')),
 CONSTRAINT ck_order_items_updated CHECK(updated_at>=created_at),
 CONSTRAINT ck_order_items_deleted_pair CHECK((deleted_at IS NULL)=(deleted_by IS NULL)),
 CONSTRAINT ck_order_items_version CHECK(version>=0)
);
CREATE INDEX ix_order_items_order ON order_items(order_id,created_at) WHERE deleted_at IS NULL;
CREATE INDEX ix_order_items_menu_item ON order_items(menu_item_id);
CREATE INDEX ix_order_items_product ON order_items(product_id);
CREATE INDEX ix_order_items_order_status ON order_items(order_id,status) WHERE deleted_at IS NULL;
