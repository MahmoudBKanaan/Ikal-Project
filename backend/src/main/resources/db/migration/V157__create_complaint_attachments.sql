ALTER TABLE file_assets DROP CONSTRAINT ck_file_assets_purpose_valid;
ALTER TABLE file_assets ADD CONSTRAINT ck_file_assets_purpose_valid CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE',
    'COMPLAINT_ATTACHMENT', 'OTHER'));

ALTER TABLE file_upload_tickets DROP CONSTRAINT ck_file_upload_tickets_purpose;
ALTER TABLE file_upload_tickets ADD CONSTRAINT ck_file_upload_tickets_purpose CHECK (purpose IN (
    'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
    'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'PROFILE_IMAGE',
    'COMPLAINT_ATTACHMENT', 'OTHER'));

CREATE TABLE complaint_attachments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    file_asset_id UUID NOT NULL REFERENCES file_assets(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_complaint_attachments_file UNIQUE (file_asset_id),
    CONSTRAINT uq_complaint_attachments_pair UNIQUE (complaint_id, file_asset_id)
);

CREATE INDEX ix_complaint_attachments_complaint ON complaint_attachments (complaint_id);
