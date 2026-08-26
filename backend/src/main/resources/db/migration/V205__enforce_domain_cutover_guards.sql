-- Preserve the generic store as history only and apply the original lossless
-- validation envelope to the first-stage family tables.
DO $constraints$
DECLARE table_name text;
BEGIN
  FOREACH table_name IN ARRAY ARRAY[
    'promotions','coupons','coupon_redemptions','loyalty_rules','loyalty_tiers',
    'loyalty_transactions','wallet_accounts','wallet_transactions',
    'attendance_shifts','attendance_records','attendance_corrections',
    'recruitment_application_notes'
  ]
  LOOP
    EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I CHECK (btrim(name_en) <> '''' AND btrim(name_ar) <> '''')',
                   table_name, 'ck_' || table_name || '_names');
    EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I CHECK (currency ~ ''^[A-Z]{3}$'')',
                   table_name, 'ck_' || table_name || '_currency');
    EXECUTE format($sql$ALTER TABLE %I ADD CONSTRAINT %I CHECK (
      (amount IS NULL OR amount >= 0) AND (tax_amount IS NULL OR tax_amount >= 0)
      AND (total_amount IS NULL OR total_amount >= 0)
      AND (unit_price IS NULL OR unit_price >= 0) AND (quantity IS NULL OR quantity >= 0))$sql$,
      table_name, 'ck_' || table_name || '_nonnegative');
    EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))',
                   table_name, 'ck_' || table_name || '_deleted_pair');
    EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I CHECK (version >= 0 AND updated_at >= created_at)',
                   table_name, 'ck_' || table_name || '_lifecycle');
  END LOOP;
END
$constraints$;

CREATE OR REPLACE FUNCTION protect_migrated_management_document() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE row_id UUID; row_family VARCHAR(40);
BEGIN
  row_id := CASE WHEN TG_OP = 'INSERT' THEN NEW.id ELSE OLD.id END;
  row_family := CASE WHEN TG_OP = 'INSERT' THEN NEW.family ELSE OLD.family END;
  IF row_family IN (
    'PROMOTION','COUPON','COUPON_REDEMPTION','LOYALTY_RULE','LOYALTY_TIER',
    'LOYALTY_ADJUSTMENT','WALLET_ACCOUNT','WALLET_ADJUSTMENT','DELIVERY_ZONE',
    'INVENTORY_ITEM','INVENTORY_LOCATION','INVENTORY_MOVEMENT','INVENTORY_COUNT',
    'PURCHASE_SUPPLIER','PURCHASE_ORDER','GOODS_RECEIPT','WASTE_EVENT','ACCOUNT',
    'ACCOUNTING_PERIOD','JOURNAL','SALARY_PROFILE','PAYROLL_RUN','PAYROLL_ADVANCE',
    'ATTENDANCE_SHIFT','ATTENDANCE_RECORD','ATTENDANCE_CORRECTION','ONBOARDING',
    'TERMINATION','NOTIFICATION_SEND','NOTIFICATION_DELIVERY','REPORT_RUN',
    'REPORT_EXPORT','APPLICATION_NOTE'
  ) OR EXISTS (
    SELECT 1 FROM management_document_domain_links WHERE source_document_id = row_id
  ) THEN
    RAISE EXCEPTION 'management_documents is historical; use the dedicated domain aggregate for %', row_family;
  END IF;
  RETURN CASE WHEN TG_OP = 'DELETE' THEN OLD ELSE NEW END;
END;
$$;
DROP TRIGGER trg_management_documents_migrated_immutable ON management_documents;
CREATE TRIGGER trg_management_documents_historical_only
  BEFORE INSERT OR UPDATE OR DELETE ON management_documents FOR EACH ROW
  EXECUTE FUNCTION protect_migrated_management_document();
