-- V170 — Simplified tax invoices, legal-entity issuer data, VAT/ZATCA simulator.
-- Next available Flyway version after V169. Does not reset data.
-- Authority: KB v3.1 §29 CustomerInvoice / TaxCode / ZatcaProfile / ZatcaSubmission;
--            §30.3 snapshots; §37 IFM-45; §39 MOB-13/MOB-18 receipt; production
--            ZATCA certification is explicitly out of scope.

-- ---------------------------------------------------------------------------
-- Legal entity structured issuer data (synthetic / test values only)
-- ---------------------------------------------------------------------------
ALTER TABLE legal_entities
    ADD COLUMN IF NOT EXISTS commercial_registration_scheme VARCHAR(40),
    ADD COLUMN IF NOT EXISTS street VARCHAR(255),
    ADD COLUMN IF NOT EXISTS building_number VARCHAR(16),
    ADD COLUMN IF NOT EXISTS additional_number VARCHAR(16),
    ADD COLUMN IF NOT EXISTS district VARCHAR(120),
    ADD COLUMN IF NOT EXISTS province VARCHAR(120),
    ADD COLUMN IF NOT EXISTS postal_code VARCHAR(16),
    ADD COLUMN IF NOT EXISTS branch_identifier VARCHAR(64),
    ADD COLUMN IF NOT EXISTS contact_email VARCHAR(255),
    ADD COLUMN IF NOT EXISTS contact_phone VARCHAR(50),
    ADD COLUMN IF NOT EXISTS tax_registration_status VARCHAR(40) NOT NULL DEFAULT 'REGISTERED',
    ADD COLUMN IF NOT EXISTS synthetic_test_data BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE legal_entities
SET commercial_registration_scheme = COALESCE(commercial_registration_scheme, 'CRN'),
    tax_registration_status = COALESCE(tax_registration_status, 'REGISTERED'),
    synthetic_test_data = TRUE
WHERE deleted_at IS NULL;

-- Documented ZATCA-style sample identities. These are synthetic development
-- values, not real taxpayer credentials. Unique per existing brand LE.
UPDATE legal_entities le
SET street = COALESCE(NULLIF(btrim(le.street), ''), 'King Fahd Road'),
    building_number = COALESCE(NULLIF(btrim(le.building_number), ''), '1234'),
    additional_number = COALESCE(NULLIF(btrim(le.additional_number), ''), '5678'),
    district = COALESCE(NULLIF(btrim(le.district), ''), 'Al Aziziyah'),
    city = COALESCE(NULLIF(btrim(le.city), ''), 'Abha'),
    province = COALESCE(NULLIF(btrim(le.province), ''), 'Asir'),
    postal_code = COALESCE(NULLIF(btrim(le.postal_code), ''), '61411'),
    country_code = COALESCE(le.country_code, 'SA'),
    branch_identifier = COALESCE(NULLIF(btrim(le.branch_identifier), ''), '0000'),
    contact_email = COALESCE(NULLIF(btrim(le.contact_email), ''), 'dev-invoices@ikal.local'),
    contact_phone = COALESCE(NULLIF(btrim(le.contact_phone), ''), '+966170000000'),
    commercial_registration_scheme = 'CRN',
    tax_registration_status = 'REGISTERED',
    synthetic_test_data = TRUE,
    vat_registration_number = CASE
        WHEN le.vat_registration_number IS NULL
          OR btrim(le.vat_registration_number) = ''
          OR le.vat_registration_number LIKE 'DEV-VAT-%'
            THEN CASE b.brand_code
                WHEN 'LUQMA' THEN '399999999900003'
                WHEN 'SHHALA' THEN '399999999900010'
                WHEN 'SHABAB' THEN '399999999900027'
                WHEN 'CHEESYPAL' THEN '399999999900034'
                ELSE '39999999990999' || lpad((abs(hashtext(le.id::text)) % 10)::text, 1, '0')
            END
        ELSE le.vat_registration_number
    END,
    updated_at = now()
FROM brands b
WHERE b.legal_entity_id = le.id
  AND le.deleted_at IS NULL;

UPDATE legal_entities
SET street = COALESCE(NULLIF(btrim(street), ''), 'King Fahd Road'),
    building_number = COALESCE(NULLIF(btrim(building_number), ''), '1234'),
    additional_number = COALESCE(NULLIF(btrim(additional_number), ''), '5678'),
    district = COALESCE(NULLIF(btrim(district), ''), 'Al Aziziyah'),
    city = COALESCE(NULLIF(btrim(city), ''), 'Abha'),
    province = COALESCE(NULLIF(btrim(province), ''), 'Asir'),
    postal_code = COALESCE(NULLIF(btrim(postal_code), ''), '61411'),
    country_code = COALESCE(country_code, 'SA'),
    commercial_registration_scheme = COALESCE(commercial_registration_scheme, 'CRN'),
    synthetic_test_data = TRUE
WHERE deleted_at IS NULL
  AND (street IS NULL OR building_number IS NULL OR postal_code IS NULL);

ALTER TABLE legal_entities
    ADD CONSTRAINT ck_legal_entities_tax_registration_status
        CHECK (tax_registration_status IN ('REGISTERED', 'NOT_REGISTERED', 'PENDING'));

ALTER TABLE file_assets
    ADD COLUMN IF NOT EXISTS sha256 CHAR(64);

ALTER TABLE file_assets DROP CONSTRAINT ck_file_assets_purpose_valid;
ALTER TABLE file_assets ADD CONSTRAINT ck_file_assets_purpose_valid CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE',
    'COMPLAINT_ATTACHMENT', 'CUSTOMER_INVOICE_PDF', 'CUSTOMER_INVOICE_XML', 'OTHER'));

ALTER TABLE file_upload_tickets DROP CONSTRAINT ck_file_upload_tickets_purpose;
ALTER TABLE file_upload_tickets ADD CONSTRAINT ck_file_upload_tickets_purpose CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE',
    'COMPLAINT_ATTACHMENT', 'CUSTOMER_INVOICE_PDF', 'CUSTOMER_INVOICE_XML', 'OTHER'));

-- ---------------------------------------------------------------------------
-- Backfill order.legal_entity_id from the brand. Never overwrite a non-null value.
-- ---------------------------------------------------------------------------
UPDATE orders o
SET legal_entity_id = b.legal_entity_id,
    updated_at = now()
FROM brands b
WHERE o.legal_entity_id IS NULL
  AND o.deleted_at IS NULL
  AND o.brand_id = b.id
  AND b.legal_entity_id IS NOT NULL
  AND b.deleted_at IS NULL;

CREATE OR REPLACE VIEW invoice_legal_entity_backfill_report AS
SELECT
    o.id AS order_id,
    o.order_number,
    o.brand_id,
    o.outlet_id,
    o.legal_entity_id AS order_legal_entity_id,
    b.legal_entity_id AS brand_legal_entity_id,
    ou.legal_entity_id AS outlet_legal_entity_id,
    CASE
        WHEN o.legal_entity_id IS NULL AND b.legal_entity_id IS NULL
            THEN 'UNRESOLVED_NO_BRAND_LEGAL_ENTITY'
        WHEN o.legal_entity_id IS NULL
            THEN 'UNRESOLVED_AFTER_BACKFILL'
        WHEN ou.legal_entity_id IS NOT NULL
             AND b.legal_entity_id IS NOT NULL
             AND ou.legal_entity_id <> b.legal_entity_id
            THEN 'CONFLICT_BRAND_OUTLET_MISMATCH'
        WHEN o.legal_entity_id IS NOT NULL
             AND b.legal_entity_id IS NOT NULL
             AND o.legal_entity_id <> b.legal_entity_id
            THEN 'ORDER_DIFFERS_FROM_CURRENT_BRAND'
        ELSE 'OK'
    END AS resolution_status
FROM orders o
JOIN brands b ON b.id = o.brand_id
LEFT JOIN outlets ou ON ou.id = o.outlet_id AND ou.deleted_at IS NULL
WHERE o.deleted_at IS NULL;

-- ---------------------------------------------------------------------------
-- Tax codes
-- ---------------------------------------------------------------------------
CREATE TABLE tax_codes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    code VARCHAR(40) NOT NULL,
    rate NUMERIC(9,6) NOT NULL,
    tax_type VARCHAR(40) NOT NULL,
    category VARCHAR(8) NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_tax_codes_legal_entity_code UNIQUE (legal_entity_id, code),
    CONSTRAINT ck_tax_codes_rate CHECK (rate >= 0 AND rate <= 1),
    CONSTRAINT ck_tax_codes_type CHECK (tax_type IN ('VAT', 'EXEMPT', 'ZERO_RATED', 'OUT_OF_SCOPE')),
    CONSTRAINT ck_tax_codes_category CHECK (category IN ('S', 'Z', 'E', 'O')),
    CONSTRAINT ck_tax_codes_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_tax_codes_validity CHECK (valid_to IS NULL OR valid_to >= valid_from),
    CONSTRAINT ck_tax_codes_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_tax_codes_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_tax_codes_version_non_negative CHECK (version >= 0)
);
CREATE INDEX ix_tax_codes_legal_entity ON tax_codes(legal_entity_id) WHERE deleted_at IS NULL;

-- ---------------------------------------------------------------------------
-- ZATCA profiles (credential references only — never plaintext keys)
-- ---------------------------------------------------------------------------
CREATE TABLE zatca_profiles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    environment VARCHAR(30) NOT NULL,
    configuration_json TEXT,
    credential_reference VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL,
    simulation BOOLEAN NOT NULL DEFAULT TRUE,
    production_approved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_zatca_profiles_legal_entity UNIQUE (legal_entity_id),
    CONSTRAINT ck_zatca_profiles_environment CHECK (environment IN ('SIMULATION', 'SANDBOX', 'PRODUCTION')),
    CONSTRAINT ck_zatca_profiles_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'PENDING')),
    CONSTRAINT ck_zatca_profiles_production_closed
        CHECK (production_approved = FALSE OR (environment = 'PRODUCTION' AND simulation = FALSE)),
    CONSTRAINT ck_zatca_profiles_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_zatca_profiles_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_zatca_profiles_version_non_negative CHECK (version >= 0)
);

-- ---------------------------------------------------------------------------
-- Invoice number sequences (legal entity + document type + calendar year)
-- ---------------------------------------------------------------------------
CREATE TABLE invoice_number_sequences (
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    document_type VARCHAR(40) NOT NULL,
    year INTEGER NOT NULL,
    last_value BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (legal_entity_id, document_type, year),
    CONSTRAINT ck_invoice_number_sequences_year CHECK (year >= 2020 AND year <= 2100),
    CONSTRAINT ck_invoice_number_sequences_last_value CHECK (last_value >= 0)
);

-- ---------------------------------------------------------------------------
-- Customer invoices (immutable snapshot after issuance)
-- ---------------------------------------------------------------------------
CREATE TABLE customer_invoices (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    brand_id UUID NOT NULL REFERENCES brands(id),
    outlet_id UUID REFERENCES outlets(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    customer_id UUID REFERENCES customers(id),
    invoice_number VARCHAR(64) NOT NULL,
    invoice_uuid UUID NOT NULL,
    invoice_type VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    supply_at TIMESTAMPTZ,
    currency VARCHAR(3) NOT NULL,
    tax_exclusive_total NUMERIC(19,4) NOT NULL,
    line_discount_total NUMERIC(19,4) NOT NULL,
    order_discount_total NUMERIC(19,4) NOT NULL,
    delivery_charge NUMERIC(19,4) NOT NULL,
    other_allowance_total NUMERIC(19,4) NOT NULL DEFAULT 0,
    other_charge_total NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax_total NUMERIC(19,4) NOT NULL,
    tax_inclusive_total NUMERIC(19,4) NOT NULL,
    prepaid_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    payable_amount NUMERIC(19,4) NOT NULL,
    payment_method VARCHAR(40),
    order_number_snapshot VARCHAR(24),
    supplier_legal_name_ar VARCHAR(255) NOT NULL,
    supplier_legal_name_en VARCHAR(255) NOT NULL,
    supplier_vat_number VARCHAR(80) NOT NULL,
    supplier_cr_number VARCHAR(80),
    supplier_cr_scheme VARCHAR(40),
    supplier_street VARCHAR(255) NOT NULL,
    supplier_building_number VARCHAR(16) NOT NULL,
    supplier_additional_number VARCHAR(16),
    supplier_district VARCHAR(120),
    supplier_city VARCHAR(120) NOT NULL,
    supplier_province VARCHAR(120),
    supplier_postal_code VARCHAR(16) NOT NULL,
    supplier_country_code CHAR(2) NOT NULL,
    supplier_branch_identifier VARCHAR(64),
    customer_name VARCHAR(255),
    customer_vat_number VARCHAR(80),
    xml_sha256 CHAR(64),
    pdf_sha256 CHAR(64),
    qr_payload TEXT,
    invoice_counter_value BIGINT,
    previous_invoice_hash VARCHAR(128),
    pdf_file_asset_id UUID REFERENCES file_assets(id),
    xml_file_asset_id UUID REFERENCES file_assets(id),
    zatca_profile_id UUID REFERENCES zatca_profiles(id),
    zatca_environment VARCHAR(30) NOT NULL,
    simulation BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_customer_invoices_number UNIQUE (invoice_number),
    CONSTRAINT uq_customer_invoices_uuid UNIQUE (invoice_uuid),
    CONSTRAINT uq_customer_invoices_order_original_type UNIQUE (order_id, invoice_type),
    CONSTRAINT ck_customer_invoices_type CHECK (invoice_type IN (
        'SIMPLIFIED_TAX_INVOICE', 'STANDARD_TAX_INVOICE', 'CREDIT_NOTE', 'DEBIT_NOTE')),
    CONSTRAINT ck_customer_invoices_status CHECK (status IN (
        'ISSUED', 'CANCELLED', 'SUPERSEDED')),
    CONSTRAINT ck_customer_invoices_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_customer_invoices_money_non_negative CHECK (
        tax_exclusive_total >= 0 AND line_discount_total >= 0 AND order_discount_total >= 0
        AND delivery_charge >= 0 AND other_allowance_total >= 0 AND other_charge_total >= 0
        AND tax_total >= 0 AND tax_inclusive_total >= 0 AND prepaid_amount >= 0
        AND payable_amount >= 0),
    CONSTRAINT ck_customer_invoices_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_invoices_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_customer_invoices_version_non_negative CHECK (version >= 0)
);
CREATE INDEX ix_customer_invoices_order ON customer_invoices(order_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_customer_invoices_legal_entity ON customer_invoices(legal_entity_id, issued_at DESC)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_customer_invoices_company ON customer_invoices(ikal_company_id)
    WHERE deleted_at IS NULL;

CREATE TABLE customer_invoice_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    invoice_id UUID NOT NULL REFERENCES customer_invoices(id),
    order_item_id UUID REFERENCES order_items(id),
    line_number INTEGER NOT NULL,
    item_name_ar VARCHAR(255) NOT NULL,
    item_name_en VARCHAR(255) NOT NULL,
    quantity NUMERIC(12,3) NOT NULL,
    unit VARCHAR(16) NOT NULL DEFAULT 'PCE',
    unit_price_exclusive NUMERIC(19,4) NOT NULL,
    gross_amount NUMERIC(19,4) NOT NULL,
    line_discount NUMERIC(19,4) NOT NULL DEFAULT 0,
    taxable_amount NUMERIC(19,4) NOT NULL,
    vat_category VARCHAR(8) NOT NULL,
    vat_rate NUMERIC(9,6) NOT NULL,
    vat_amount NUMERIC(19,4) NOT NULL,
    total_inclusive NUMERIC(19,4) NOT NULL,
    rounding_adjustment NUMERIC(19,4) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_customer_invoice_lines_number UNIQUE (invoice_id, line_number),
    CONSTRAINT ck_customer_invoice_lines_quantity CHECK (quantity > 0),
    CONSTRAINT ck_customer_invoice_lines_money CHECK (
        unit_price_exclusive >= 0 AND gross_amount >= 0 AND line_discount >= 0
        AND taxable_amount >= 0 AND vat_amount >= 0 AND total_inclusive >= 0),
    CONSTRAINT ck_customer_invoice_lines_category CHECK (vat_category IN ('S', 'Z', 'E', 'O')),
    CONSTRAINT ck_customer_invoice_lines_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_invoice_lines_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_customer_invoice_lines_version_non_negative CHECK (version >= 0)
);
CREATE INDEX ix_customer_invoice_lines_invoice ON customer_invoice_lines(invoice_id);

CREATE TABLE invoice_tax_subtotals (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    invoice_id UUID NOT NULL REFERENCES customer_invoices(id),
    vat_category VARCHAR(8) NOT NULL,
    vat_rate NUMERIC(9,6) NOT NULL,
    taxable_amount NUMERIC(19,4) NOT NULL,
    tax_amount NUMERIC(19,4) NOT NULL,
    exemption_reason_code VARCHAR(40),
    exemption_reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_invoice_tax_subtotals UNIQUE (invoice_id, vat_category, vat_rate),
    CONSTRAINT ck_invoice_tax_subtotals_money CHECK (taxable_amount >= 0 AND tax_amount >= 0),
    CONSTRAINT ck_invoice_tax_subtotals_category CHECK (vat_category IN ('S', 'Z', 'E', 'O')),
    CONSTRAINT ck_invoice_tax_subtotals_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_invoice_tax_subtotals_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_invoice_tax_subtotals_version_non_negative CHECK (version >= 0)
);

CREATE TABLE zatca_submissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    invoice_id UUID NOT NULL REFERENCES customer_invoices(id),
    zatca_profile_id UUID NOT NULL REFERENCES zatca_profiles(id),
    payload_sha256 CHAR(64) NOT NULL,
    status VARCHAR(40) NOT NULL,
    outcome VARCHAR(40),
    external_reference VARCHAR(255),
    request_metadata TEXT,
    response_metadata TEXT,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_zatca_submissions_status CHECK (status IN (
        'REQUESTED', 'ACCEPTED', 'ACCEPTED_WITH_WARNINGS', 'REJECTED',
        'RETRYABLE_FAILURE', 'TIMEOUT', 'DUPLICATE')),
    CONSTRAINT ck_zatca_submissions_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_zatca_submissions_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_zatca_submissions_version_non_negative CHECK (version >= 0)
);
CREATE INDEX ix_zatca_submissions_invoice ON zatca_submissions(invoice_id, created_at DESC);

CREATE TABLE vat_reports (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID NOT NULL REFERENCES legal_entities(id),
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    output_vat NUMERIC(19,4) NOT NULL DEFAULT 0,
    input_vat NUMERIC(19,4) NOT NULL DEFAULT 0,
    net_vat NUMERIC(19,4) NOT NULL DEFAULT 0,
    generated_at TIMESTAMPTZ,
    finalized_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_vat_reports_period CHECK (period_end >= period_start),
    CONSTRAINT ck_vat_reports_status CHECK (status IN ('DRAFT', 'GENERATED', 'FINALIZED')),
    CONSTRAINT ck_vat_reports_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_vat_reports_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_vat_reports_version_non_negative CHECK (version >= 0)
);

CREATE TABLE customer_invoice_idempotency_keys (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    actor_user_id UUID NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    order_id UUID NOT NULL REFERENCES orders(id),
    invoice_id UUID NOT NULL REFERENCES customer_invoices(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_customer_invoice_idempotency UNIQUE (ikal_company_id, actor_user_id, idempotency_key)
);

-- ---------------------------------------------------------------------------
-- Permissions and CEO assignment
-- ---------------------------------------------------------------------------
INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES
    ('vat.read', 'vat', 'report', 'read', 'Read VAT reports and tax codes', 'عرض تقارير ضريبة القيمة المضافة ورموز الضريبة'),
    ('vat.manage', 'vat', 'report', 'manage', 'Manage VAT reports and tax codes', 'إدارة تقارير ضريبة القيمة المضافة ورموز الضريبة'),
    ('zatca.manage', 'zatca', 'profile', 'manage', 'Manage ZATCA simulator profiles and submissions', 'إدارة ملفات ومحاكاة هيئة الزكاة والضريبة والجمارك')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code IN ('vat.read', 'vat.manage', 'zatca.manage')
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code IN ('ceo', 'dev_super_admin', 'finance_manager', 'system_admin')
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Seed tax codes and simulation profiles for existing legal entities
-- ---------------------------------------------------------------------------
INSERT INTO tax_codes (
    id, ikal_company_id, legal_entity_id, code, rate, tax_type, category,
    valid_from, status
)
SELECT
    md5('tax-code-s15-' || le.id::text)::uuid,
    le.ikal_company_id,
    le.id,
    'VAT_S_15',
    0.150000,
    'VAT',
    'S',
    DATE '2024-01-01',
    'ACTIVE'
FROM legal_entities le
WHERE le.deleted_at IS NULL
ON CONFLICT (legal_entity_id, code) DO NOTHING;

INSERT INTO zatca_profiles (
    id, ikal_company_id, legal_entity_id, environment, configuration_json,
    credential_reference, status, simulation, production_approved
)
SELECT
    md5('zatca-profile-' || le.id::text)::uuid,
    le.ikal_company_id,
    le.id,
    'SIMULATION',
    '{"phase":"2-simulator","ubl":"2.1","dictionary":"ZATCA-XML-Implementation-Standard-2022-08-24","documentType":"388","subtype":"0200000"}',
    'secret-ref:dev/zatca-simulator/' || le.id::text,
    'ACTIVE',
    TRUE,
    FALSE
FROM legal_entities le
WHERE le.deleted_at IS NULL
ON CONFLICT (legal_entity_id) DO NOTHING;
