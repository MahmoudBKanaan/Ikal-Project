-- Keep the database purpose constraints aligned with FilePurpose.CATEGORY_ICON.
-- V244 added menu_categories.icon_file_id, but the shared upload lifecycle must
-- first persist a CATEGORY_ICON ticket and then its scanned file asset.
ALTER TABLE file_upload_tickets
    DROP CONSTRAINT IF EXISTS ck_file_upload_tickets_purpose;

ALTER TABLE file_upload_tickets
    ADD CONSTRAINT ck_file_upload_tickets_purpose CHECK (purpose IN (
        'MENU_IMAGE', 'CATEGORY_ICON', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV',
        'EMPLOYEE_DOCUMENT', 'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE',
        'PROFILE_IMAGE', 'COMPLAINT_ATTACHMENT', 'CUSTOMER_INVOICE_PDF',
        'CUSTOMER_INVOICE_XML', 'REPORT_EXPORT', 'WASTE_EVIDENCE', 'OTHER'
    ));

ALTER TABLE file_assets
    DROP CONSTRAINT IF EXISTS ck_file_assets_purpose_valid;

ALTER TABLE file_assets
    ADD CONSTRAINT ck_file_assets_purpose_valid CHECK (purpose IN (
        'MENU_IMAGE', 'CATEGORY_ICON', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV',
        'EMPLOYEE_DOCUMENT', 'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE',
        'PROFILE_IMAGE', 'COMPLAINT_ATTACHMENT', 'CUSTOMER_INVOICE_PDF',
        'CUSTOMER_INVOICE_XML', 'REPORT_EXPORT', 'WASTE_EVIDENCE', 'OTHER'
    ));
