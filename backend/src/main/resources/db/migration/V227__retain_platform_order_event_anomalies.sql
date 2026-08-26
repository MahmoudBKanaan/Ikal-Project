-- IFM-48: retain every provider event for the restricted operations queue while
-- preserving atomic duplicate protection for unsequenced legacy ingestion.
ALTER TABLE platform_order_payloads
    DROP CONSTRAINT uq_platform_order_external_key;

CREATE UNIQUE INDEX uq_platform_order_unsequenced_external_key
    ON platform_order_payloads
       (sales_channel_id,integration_account_key,external_order_id)
    WHERE event_sequence IS NULL AND deleted_at IS NULL;

CREATE INDEX ix_platform_order_external_history
    ON platform_order_payloads
       (ikal_company_id,sales_channel_id,integration_account_key,external_order_id,created_at,id)
    WHERE deleted_at IS NULL;

COMMENT ON COLUMN platform_order_payloads.failure_code IS
    'Operator-safe disposition including OUT_OF_ORDER, DUPLICATE_EXTERNAL_ID, MAPPING_ERROR and ORDER_CREATION_ERROR.';
