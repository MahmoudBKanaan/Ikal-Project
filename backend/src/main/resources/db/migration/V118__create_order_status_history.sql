-- SKB 20.4: append-only order lifecycle history.
CREATE TABLE order_status_history (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(), order_id UUID NOT NULL REFERENCES orders(id),
 from_status VARCHAR(40) NOT NULL, to_status VARCHAR(40) NOT NULL,
 changed_by UUID, reason VARCHAR(1000), changed_at TIMESTAMPTZ NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_order_status_history_from CHECK(from_status IN('DRAFT','PLACED','ACCEPTED','SENT_TO_KITCHEN','PREPARING','READY','OUT_FOR_DELIVERY','COMPLETED','CANCELLED','REFUND_REQUESTED','REFUNDED')),
 CONSTRAINT ck_order_status_history_to CHECK(to_status IN('DRAFT','PLACED','ACCEPTED','SENT_TO_KITCHEN','PREPARING','READY','OUT_FOR_DELIVERY','COMPLETED','CANCELLED','REFUND_REQUESTED','REFUNDED')),
 CONSTRAINT ck_order_status_history_changed CHECK(from_status<>to_status),
 CONSTRAINT ck_order_status_history_reason CHECK(reason IS NULL OR btrim(reason)<>''),
 CONSTRAINT ck_order_status_history_updated CHECK(updated_at>=created_at),
 CONSTRAINT ck_order_status_history_not_deleted CHECK(deleted_at IS NULL AND deleted_by IS NULL),
 CONSTRAINT ck_order_status_history_version CHECK(version=0)
);
CREATE INDEX ix_order_status_history_order_changed
 ON order_status_history(order_id,changed_at,id);

CREATE FUNCTION reject_order_status_history_mutation() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 RAISE EXCEPTION 'order_status_history is append-only';
END $$;
CREATE TRIGGER trg_order_status_history_no_update
 BEFORE UPDATE ON order_status_history FOR EACH ROW EXECUTE FUNCTION reject_order_status_history_mutation();
CREATE TRIGGER trg_order_status_history_no_delete
 BEFORE DELETE ON order_status_history FOR EACH ROW EXECUTE FUNCTION reject_order_status_history_mutation();
