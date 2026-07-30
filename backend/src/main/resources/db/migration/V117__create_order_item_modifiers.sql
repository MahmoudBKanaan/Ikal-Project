-- SKB 20.3 / 34: immutable order-time modifier name and price snapshots.
CREATE TABLE order_item_modifiers (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
 order_item_id UUID NOT NULL REFERENCES order_items(id),
 modifier_id UUID NOT NULL REFERENCES modifiers(id),
 modifier_name_snapshot_en VARCHAR(255) NOT NULL,
 modifier_name_snapshot_ar VARCHAR(255) NOT NULL,
 price_delta_snapshot NUMERIC(19,4) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT uq_order_item_modifiers_item_modifier UNIQUE(order_item_id,modifier_id),
 CONSTRAINT ck_order_item_modifiers_name_en CHECK(btrim(modifier_name_snapshot_en)<>''),
 CONSTRAINT ck_order_item_modifiers_name_ar CHECK(btrim(modifier_name_snapshot_ar)<>''),
 CONSTRAINT ck_order_item_modifiers_price CHECK(price_delta_snapshot>=0),
 CONSTRAINT ck_order_item_modifiers_updated CHECK(updated_at>=created_at),
 CONSTRAINT ck_order_item_modifiers_deleted_pair CHECK((deleted_at IS NULL)=(deleted_by IS NULL)),
 CONSTRAINT ck_order_item_modifiers_version CHECK(version>=0)
);
CREATE INDEX ix_order_item_modifiers_item ON order_item_modifiers(order_item_id,created_at)
 WHERE deleted_at IS NULL;
CREATE INDEX ix_order_item_modifiers_modifier ON order_item_modifiers(modifier_id);
