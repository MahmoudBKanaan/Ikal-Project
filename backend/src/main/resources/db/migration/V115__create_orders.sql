-- SKB 20.1 / 34: server-authoritative order aggregate.
CREATE TABLE orders (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
 ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
 legal_entity_id UUID REFERENCES legal_entities(id), brand_id UUID NOT NULL REFERENCES brands(id),
 outlet_id UUID REFERENCES outlets(id), kitchen_id UUID REFERENCES kitchens(id),
 customer_id UUID REFERENCES customers(id), sales_channel_id UUID NOT NULL REFERENCES sales_channels(id),
 order_type VARCHAR(40) NOT NULL, status VARCHAR(40) NOT NULL,
 subtotal NUMERIC(19,4) NOT NULL, discount_total NUMERIC(19,4) NOT NULL,
 delivery_fee NUMERIC(19,4) NOT NULL, tax_total NUMERIC(19,4) NOT NULL,
 grand_total NUMERIC(19,4) NOT NULL, currency VARCHAR(3) NOT NULL,
 customer_note VARCHAR(1000), placed_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_orders_type CHECK(order_type IN('PICKUP','DELIVERY','DINE_IN','DRIVE_THROUGH','PLATFORM_DELIVERY')),
 CONSTRAINT ck_orders_status CHECK(status IN('DRAFT','PLACED','ACCEPTED','SENT_TO_KITCHEN','PREPARING','READY','OUT_FOR_DELIVERY','COMPLETED','CANCELLED','REFUND_REQUESTED','REFUNDED')),
 CONSTRAINT ck_orders_money_non_negative CHECK(subtotal>=0 AND discount_total>=0 AND delivery_fee>=0 AND tax_total>=0 AND grand_total>=0),
 CONSTRAINT ck_orders_discount CHECK(discount_total<=subtotal),
 CONSTRAINT ck_orders_total CHECK(grand_total=subtotal-discount_total+delivery_fee+tax_total),
 CONSTRAINT ck_orders_currency CHECK(currency ~ '^[A-Z]{3}$'),
 CONSTRAINT ck_orders_placed_at CHECK((status='DRAFT' AND placed_at IS NULL) OR (status<>'DRAFT' AND placed_at IS NOT NULL) OR status='CANCELLED'),
 CONSTRAINT ck_orders_updated_after_created CHECK(updated_at>=created_at),
 CONSTRAINT ck_orders_deleted_pair CHECK((deleted_at IS NULL)=(deleted_by IS NULL)),
 CONSTRAINT ck_orders_version_non_negative CHECK(version>=0)
);
CREATE INDEX ix_orders_company ON orders(ikal_company_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_orders_brand_status ON orders(brand_id,status) WHERE deleted_at IS NULL;
CREATE INDEX ix_orders_customer_created ON orders(customer_id,created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_orders_outlet_status ON orders(outlet_id,status) WHERE deleted_at IS NULL;
CREATE INDEX ix_orders_kitchen_status ON orders(kitchen_id,status) WHERE deleted_at IS NULL;
CREATE INDEX ix_orders_sales_channel ON orders(sales_channel_id) WHERE deleted_at IS NULL;

ALTER TABLE platform_order_payloads
 ADD CONSTRAINT fk_platform_order_payloads_order FOREIGN KEY(order_id) REFERENCES orders(id);
