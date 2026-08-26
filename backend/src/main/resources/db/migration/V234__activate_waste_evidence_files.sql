-- IFM-42 evidence uses the shared private upload lifecycle and can be attached
-- only after the scanner marks it CLEAN/ACTIVE.
ALTER TABLE file_assets DROP CONSTRAINT IF EXISTS ck_file_assets_purpose_valid;
ALTER TABLE file_assets ADD CONSTRAINT ck_file_assets_purpose_valid CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE',
    'COMPLAINT_ATTACHMENT', 'CUSTOMER_INVOICE_PDF', 'CUSTOMER_INVOICE_XML',
    'REPORT_EXPORT', 'WASTE_EVIDENCE', 'OTHER'));

ALTER TABLE file_upload_tickets DROP CONSTRAINT IF EXISTS ck_file_upload_tickets_purpose;
ALTER TABLE file_upload_tickets ADD CONSTRAINT ck_file_upload_tickets_purpose CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE',
    'COMPLAINT_ATTACHMENT', 'CUSTOMER_INVOICE_PDF', 'CUSTOMER_INVOICE_XML',
    'REPORT_EXPORT', 'WASTE_EVIDENCE', 'OTHER'));
