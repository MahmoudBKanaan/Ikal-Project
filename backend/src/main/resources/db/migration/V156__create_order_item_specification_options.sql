-- Immutable order-time specification option snapshots used by order detail and reorder.
CREATE TABLE order_item_specification_options (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
 order_item_id UUID NOT NULL REFERENCES order_items(id),
 specification_id UUID NOT NULL REFERENCES item_specifications(id),
 option_id UUID NOT NULL REFERENCES item_specification_options(id),
 specification_name_snapshot_en VARCHAR(255) NOT NULL,
 specification_name_snapshot_ar VARCHAR(255) NOT NULL,
 option_name_snapshot_en VARCHAR(255) NOT NULL,
 option_name_snapshot_ar VARCHAR(255) NOT NULL,
 price_delta_snapshot NUMERIC(19,4) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT uq_order_item_specification_options_item_option UNIQUE(order_item_id,option_id),
 CONSTRAINT ck_order_item_specification_options_names CHECK(
   btrim(specification_name_snapshot_en)<>'' AND btrim(specification_name_snapshot_ar)<>'' AND
   btrim(option_name_snapshot_en)<>'' AND btrim(option_name_snapshot_ar)<>''),
 CONSTRAINT ck_order_item_specification_options_updated CHECK(updated_at>=created_at),
 CONSTRAINT ck_order_item_specification_options_deleted_pair CHECK((deleted_at IS NULL)=(deleted_by IS NULL)),
 CONSTRAINT ck_order_item_specification_options_version CHECK(version>=0)
);
CREATE INDEX ix_order_item_specification_options_item
 ON order_item_specification_options(order_item_id,created_at) WHERE deleted_at IS NULL;
