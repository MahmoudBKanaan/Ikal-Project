ALTER TABLE file_assets DROP CONSTRAINT ck_file_assets_purpose_valid;
ALTER TABLE file_assets ADD CONSTRAINT ck_file_assets_purpose_valid CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE', 'OTHER'));

ALTER TABLE file_upload_tickets DROP CONSTRAINT file_upload_tickets_purpose_check;
ALTER TABLE file_upload_tickets ADD CONSTRAINT ck_file_upload_tickets_purpose CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE', 'OTHER'));

ALTER TABLE customers
    ADD COLUMN profile_image_file_id UUID REFERENCES file_assets(id);

CREATE INDEX ix_customers_profile_image_file_id
    ON customers (profile_image_file_id)
    WHERE profile_image_file_id IS NOT NULL AND deleted_at IS NULL;
