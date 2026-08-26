-- KB domain cutover: preserve generic rows as immutable history while dedicated
-- tables become the only writable/readable source for active modules.
CREATE TABLE management_document_domain_links (
    source_document_id UUID PRIMARY KEY REFERENCES management_documents(id) ON DELETE RESTRICT,
    family VARCHAR(40) NOT NULL,
    target_table VARCHAR(80) NOT NULL,
    target_id UUID NOT NULL,
    source_checksum CHAR(32) NOT NULL,
    migrated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_management_domain_target UNIQUE (target_table, target_id),
    CONSTRAINT ck_management_domain_checksum CHECK (source_checksum ~ '^[0-9a-f]{32}$')
);

-- These aggregates did not yet have physical domain tables. LIKE is deliberate:
-- it permits an ID-preserving, lossless first cutover; later domain migrations can
-- normalize columns without consulting management_documents again.
DO $migration$
DECLARE item record;
BEGIN
  FOR item IN SELECT * FROM (VALUES
    ('PROMOTION','promotions'), ('COUPON','coupons'),
    ('COUPON_REDEMPTION','coupon_redemptions'), ('LOYALTY_RULE','loyalty_rules'),
    ('LOYALTY_TIER','loyalty_tiers'), ('LOYALTY_ADJUSTMENT','loyalty_transactions'),
    ('WALLET_ACCOUNT','wallet_accounts'), ('WALLET_ADJUSTMENT','wallet_transactions'),
    ('ATTENDANCE_SHIFT','attendance_shifts'), ('ATTENDANCE_RECORD','attendance_records'),
    ('ATTENDANCE_CORRECTION','attendance_corrections'),
    ('APPLICATION_NOTE','recruitment_application_notes')
  ) AS values(family, table_name)
  LOOP
    EXECUTE format('CREATE TABLE %I (LIKE management_documents INCLUDING DEFAULTS INCLUDING STORAGE)', item.table_name);
    EXECUTE format('ALTER TABLE %I ADD PRIMARY KEY (id)', item.table_name);
    EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I CHECK (family = %L)',
                   item.table_name, 'ck_' || item.table_name || '_family', item.family);
    EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I FOREIGN KEY (ikal_company_id) REFERENCES ikal_companies(id)',
                   item.table_name, 'fk_' || item.table_name || '_company');
    EXECUTE format('CREATE UNIQUE INDEX %I ON %I (ikal_company_id, lower(code)) WHERE deleted_at IS NULL AND code IS NOT NULL',
                   'uq_' || item.table_name || '_code', item.table_name);
    EXECUTE format('CREATE INDEX %I ON %I (ikal_company_id, status) WHERE deleted_at IS NULL',
                   'ix_' || item.table_name || '_status', item.table_name);
    EXECUTE format('INSERT INTO %I SELECT * FROM management_documents WHERE family = %L ON CONFLICT (id) DO NOTHING',
                   item.table_name, item.family);
    EXECUTE format($sql$
      INSERT INTO management_document_domain_links
        (source_document_id, family, target_table, target_id, source_checksum)
      SELECT source.id, source.family, %L, target.id,
             md5(row_to_json(source)::text)
      FROM management_documents source JOIN %I target ON target.id = source.id
      WHERE source.family = %L ON CONFLICT (source_document_id) DO NOTHING
    $sql$, item.table_name, item.table_name, item.family);
  END LOOP;
END
$migration$;

-- Backfill scenarios that already have normalized domain tables. Source IDs are
-- retained wherever constraints permit, and every resolution is recorded below.
INSERT INTO inventory_items
  (id, ikal_company_id, product_variant_id, code, name_en, name_ar, base_unit,
   reorder_level, status, created_at, created_by, updated_at, updated_by, version)
SELECT document.id, document.ikal_company_id, variant.id, document.code,
       document.name_en, document.name_ar, COALESCE(document.attributes->>'unit','EA'),
       0, CASE WHEN document.status = 'INACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END,
       document.created_at, document.created_by, document.updated_at, document.updated_by, document.version
FROM management_documents document
JOIN LATERAL (
  SELECT variant.id FROM product_variants variant JOIN products product ON product.id = variant.product_id
  WHERE product.ikal_company_id = document.ikal_company_id AND variant.deleted_at IS NULL
  ORDER BY variant.created_at, variant.id LIMIT 1
) variant ON true
WHERE document.family = 'INVENTORY_ITEM' AND document.deleted_at IS NULL
ON CONFLICT DO NOTHING;

INSERT INTO storage_locations
  (id, ikal_company_id, outlet_id, kitchen_id, code, name_en, name_ar, location_type,
   status, created_at, created_by, updated_at, updated_by, version)
SELECT document.id, document.ikal_company_id, NULL, kitchen.id, document.code,
       document.name_en, document.name_ar, 'KITCHEN_STORE',
       CASE WHEN document.status = 'INACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END,
       document.created_at, document.created_by, document.updated_at, document.updated_by, document.version
FROM management_documents document
JOIN LATERAL (
  SELECT kitchen.id FROM kitchens kitchen JOIN outlets outlet ON outlet.id = kitchen.outlet_id
  WHERE kitchen.ikal_company_id = document.ikal_company_id
    AND (document.brand_id IS NULL OR outlet.brand_id = document.brand_id)
    AND kitchen.deleted_at IS NULL ORDER BY kitchen.created_at, kitchen.id LIMIT 1
) kitchen ON true
WHERE document.family = 'INVENTORY_LOCATION' AND document.deleted_at IS NULL
ON CONFLICT DO NOTHING;

INSERT INTO purchasing_suppliers
  (id, ikal_company_id, legal_entity_id, code, name_en, name_ar, status,
   created_at, created_by, updated_at, updated_by, version)
SELECT id, ikal_company_id, legal_entity_id, code, name_en, name_ar,
       CASE WHEN status = 'INACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END,
       created_at, created_by, updated_at, updated_by, version
FROM management_documents WHERE family = 'PURCHASE_SUPPLIER' AND deleted_at IS NULL
  AND legal_entity_id IS NOT NULL ON CONFLICT DO NOTHING;

INSERT INTO chart_of_accounts
  (id, ikal_company_id, legal_entity_id, code, name_en, name_ar, account_type, status,
   created_at, created_by, updated_at, updated_by, version)
SELECT id, ikal_company_id, legal_entity_id, code, name_en, name_ar,
       CASE WHEN document_type IN ('ASSET','LIABILITY','EQUITY','REVENUE','EXPENSE') THEN document_type ELSE 'ASSET' END,
       CASE WHEN status = 'INACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END,
       created_at, created_by, updated_at, updated_by, version
FROM management_documents WHERE family = 'ACCOUNT' AND deleted_at IS NULL
  AND legal_entity_id IS NOT NULL ON CONFLICT DO NOTHING;

INSERT INTO accounting_periods
  (id, ikal_company_id, legal_entity_id, code, start_date, end_date, status,
   created_at, created_by, updated_at, updated_by, version)
SELECT id, ikal_company_id, legal_entity_id, code,
       to_date(code || '-01','YYYY-MM-DD'),
       (to_date(code || '-01','YYYY-MM-DD') + interval '1 month - 1 day')::date,
       CASE WHEN status = 'CLOSED' THEN 'CLOSED' ELSE 'OPEN' END,
       created_at, created_by, updated_at, updated_by, version
FROM management_documents WHERE family = 'ACCOUNTING_PERIOD' AND deleted_at IS NULL
  AND legal_entity_id IS NOT NULL AND code ~ '^[0-9]{4}-[0-9]{2}$' ON CONFLICT DO NOTHING;

INSERT INTO salary_profiles
  (id, ikal_company_id, employee_id, currency, base_salary, allowances, deductions,
   effective_from, status, created_at, created_by, updated_at, updated_by, version)
SELECT document.id, document.ikal_company_id, employee.id, document.currency,
       COALESCE(document.amount,0), 0, 0, document.created_at::date, 'ACTIVE',
       document.created_at, document.created_by, document.updated_at, document.updated_by, document.version
FROM management_documents document
JOIN LATERAL (
  SELECT employee.id FROM employees employee
  WHERE employee.ikal_company_id = document.ikal_company_id AND employee.deleted_at IS NULL
  ORDER BY employee.created_at, employee.id LIMIT 1
) employee ON true
WHERE document.family = 'SALARY_PROFILE' AND document.deleted_at IS NULL
ON CONFLICT DO NOTHING;

-- Resolve normalized targets by stable tenant/code and retain a permanent audit crosswalk.
DO $links$
DECLARE item record;
BEGIN
  FOR item IN SELECT * FROM (VALUES
    ('DELIVERY_ZONE','delivery_zones'), ('INVENTORY_ITEM','inventory_items'),
    ('INVENTORY_LOCATION','storage_locations'), ('PURCHASE_SUPPLIER','purchasing_suppliers'),
    ('ACCOUNT','chart_of_accounts'), ('ACCOUNTING_PERIOD','accounting_periods')
  ) AS values(family, table_name)
  LOOP
    EXECUTE format($sql$
      INSERT INTO management_document_domain_links
        (source_document_id, family, target_table, target_id, source_checksum)
      SELECT source.id, source.family, %L, target.id, md5(row_to_json(source)::text)
      FROM management_documents source JOIN %I target
        ON target.ikal_company_id = source.ikal_company_id
       AND (target.id = source.id OR target.code = source.code)
      WHERE source.family = %L AND source.deleted_at IS NULL
      ON CONFLICT (source_document_id) DO NOTHING
    $sql$, item.table_name, item.table_name, item.family);
  END LOOP;
END
$links$;

INSERT INTO management_document_domain_links
  (source_document_id, family, target_table, target_id, source_checksum)
SELECT source.id, source.family, 'salary_profiles', target.id, md5(row_to_json(source)::text)
FROM management_documents source JOIN salary_profiles target ON target.id = source.id
WHERE source.family = 'SALARY_PROFILE' AND source.deleted_at IS NULL
ON CONFLICT (source_document_id) DO NOTHING;

CREATE VIEW management_document_migration_status AS
SELECT document.family, count(*) AS source_rows,
       count(link.source_document_id) AS migrated_rows,
       count(*) - count(link.source_document_id) AS unresolved_rows,
       max(link.verified_at) AS last_verified_at
FROM management_documents document
LEFT JOIN management_document_domain_links link ON link.source_document_id = document.id
WHERE document.deleted_at IS NULL
GROUP BY document.family;

-- Historical source rows remain queryable for forensic/audit purposes but can no
-- longer drift after cutover.
CREATE OR REPLACE FUNCTION protect_migrated_management_document() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
  IF EXISTS (SELECT 1 FROM management_document_domain_links WHERE source_document_id = OLD.id) THEN
    RAISE EXCEPTION 'migrated management document is immutable; use its dedicated domain aggregate';
  END IF;
  RETURN CASE WHEN TG_OP = 'DELETE' THEN OLD ELSE NEW END;
END;
$$;
CREATE TRIGGER trg_management_documents_migrated_immutable
  BEFORE UPDATE OR DELETE ON management_documents FOR EACH ROW
  EXECUTE FUNCTION protect_migrated_management_document();

-- V171 created deterministic development placeholders even when a clean
-- installation had no outlet, kitchen, product variant, legal entity, or
-- employee capable of owning the corresponding dedicated aggregate. They are
-- synthetic demo data, not business records. Retire only those unresolved,
-- checksum-identifiable placeholders; genuine unresolved rows must still stop
-- the cutover below rather than being discarded.
UPDATE management_documents document
SET deleted_at = now(),
    deleted_by = '00000000-0000-0000-0000-000000000000',
    updated_at = now(),
    updated_by = '00000000-0000-0000-0000-000000000000',
    version = version + 1
WHERE document.deleted_at IS NULL
  AND document.brand_id IS NOT NULL
  AND document.id = md5(
        'mgmt-seed-' || document.family || '-' || document.brand_id::text
      )::uuid
  AND NOT EXISTS (
    SELECT 1 FROM management_document_domain_links link
    WHERE link.source_document_id = document.id
  );

DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM management_document_migration_status
    WHERE family IN ('PROMOTION','LOYALTY_RULE','LOYALTY_TIER','DELIVERY_ZONE',
      'INVENTORY_ITEM','INVENTORY_LOCATION','PURCHASE_SUPPLIER','ACCOUNT',
      'ACCOUNTING_PERIOD','SALARY_PROFILE','ATTENDANCE_SHIFT')
      AND unresolved_rows <> 0
  ) THEN
    RAISE EXCEPTION 'active seeded management documents were not fully backfilled: %',
      (SELECT string_agg(family || '=' || unresolved_rows, ', ' ORDER BY family)
       FROM management_document_migration_status
       WHERE family IN ('PROMOTION','LOYALTY_RULE','LOYALTY_TIER','DELIVERY_ZONE',
         'INVENTORY_ITEM','INVENTORY_LOCATION','PURCHASE_SUPPLIER','ACCOUNT',
         'ACCOUNTING_PERIOD','SALARY_PROFILE','ATTENDANCE_SHIFT')
         AND unresolved_rows <> 0);
  END IF;
END $$;
