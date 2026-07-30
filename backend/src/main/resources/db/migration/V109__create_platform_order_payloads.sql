-- SKB 29.2: raw payload capture and concurrency-safe external duplicate detection.
CREATE TABLE platform_order_payloads (
 id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
 sales_channel_id UUID NOT NULL REFERENCES sales_channels(id), integration_account_id UUID,
 integration_account_key UUID GENERATED ALWAYS AS (COALESCE(integration_account_id,'00000000-0000-0000-0000-000000000000'::uuid)) STORED,
 external_order_id VARCHAR(255) NOT NULL, raw_payload_json JSONB NOT NULL, payload_hash VARCHAR(64) NOT NULL,
 status VARCHAR(30) NOT NULL, order_id UUID,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
 deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT uq_platform_order_external_key UNIQUE(sales_channel_id,integration_account_key,external_order_id),
 CONSTRAINT ck_platform_order_external_id_not_blank CHECK(btrim(external_order_id)<>''),
 CONSTRAINT ck_platform_order_payload_hash CHECK(payload_hash ~ '^[0-9a-f]{64}$'),
 CONSTRAINT ck_platform_order_payload_status CHECK(status IN('RECEIVED','PROCESSING','PROCESSED','FAILED')),
 CONSTRAINT ck_platform_order_processed_has_order CHECK(status<>'PROCESSED' OR order_id IS NOT NULL),
 CONSTRAINT ck_platform_order_order_only_when_processed CHECK(order_id IS NULL OR status='PROCESSED'),
 CONSTRAINT ck_platform_order_deleted_pair CHECK((deleted_at IS NULL)=(deleted_by IS NULL)),
 CONSTRAINT ck_platform_order_version_non_negative CHECK(version>=0)
);
CREATE INDEX ix_platform_order_payloads_status ON platform_order_payloads(status);
CREATE INDEX ix_platform_order_payloads_order_id ON platform_order_payloads(order_id);
COMMENT ON COLUMN platform_order_payloads.raw_payload_json IS 'Restricted: never expose through general APIs or logs.';
