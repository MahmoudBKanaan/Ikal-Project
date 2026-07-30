CREATE TABLE file_upload_tickets (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    original_filename VARCHAR(255) NOT NULL,
    safe_display_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(1024) NOT NULL UNIQUE,
    content_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes >= 0),
    purpose VARCHAR(50) NOT NULL CHECK (purpose IN (
        'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
        'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'OTHER')),
    uploaded_by UUID NOT NULL REFERENCES app_users(id),
    expires_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX ix_file_upload_tickets_company_status
    ON file_upload_tickets (ikal_company_id, status);
CREATE INDEX ix_file_upload_tickets_expires_at
    ON file_upload_tickets (expires_at);
