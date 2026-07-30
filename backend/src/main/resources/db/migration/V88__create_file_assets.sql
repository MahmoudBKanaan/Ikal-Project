-- SKB v3 section 27.1: metadata for files held in external object storage.
CREATE TABLE file_assets (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    legal_entity_id UUID REFERENCES legal_entities(id),
    brand_id UUID REFERENCES brands(id),
    original_filename VARCHAR(255) NOT NULL,
    safe_display_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(1024) NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    purpose VARCHAR(50) NOT NULL,
    scan_status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    uploaded_by UUID REFERENCES app_users(id),
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_file_assets_storage_key UNIQUE (storage_key),
    CONSTRAINT ck_file_assets_original_filename_not_blank
        CHECK (btrim(original_filename) <> ''),
    CONSTRAINT ck_file_assets_original_filename_no_path
        CHECK (position('/' in original_filename) = 0
            AND position(chr(92) in original_filename) = 0),
    CONSTRAINT ck_file_assets_original_filename_no_control
        CHECK (original_filename !~ '[[:cntrl:]]'),
    CONSTRAINT ck_file_assets_original_filename_extension_valid CHECK (
        original_filename ~* '\.[a-z0-9]{1,16}$'
        AND lower(substring(original_filename from '\.([^.]+)$')) NOT IN (
            'apk', 'app', 'bat', 'class', 'cmd', 'com', 'cpl', 'dex', 'dll', 'dmg',
            'elf', 'exe', 'hta', 'ipa', 'jar', 'js', 'jse', 'lnk', 'msi', 'msp',
            'php', 'pl', 'ps1', 'py', 'rb', 'reg', 'scr', 'sh', 'vb', 'vbe', 'vbs',
            'war', 'wsf')),
    CONSTRAINT ck_file_assets_safe_display_filename_not_blank
        CHECK (btrim(safe_display_filename) <> ''),
    CONSTRAINT ck_file_assets_safe_display_filename_no_path
        CHECK (position('/' in safe_display_filename) = 0
            AND position(chr(92) in safe_display_filename) = 0
            AND safe_display_filename NOT IN ('.', '..')
            AND safe_display_filename !~ '[[:cntrl:]]'),
    CONSTRAINT ck_file_assets_safe_display_filename_extension_valid CHECK (
        safe_display_filename ~* '\.[a-z0-9]{1,16}$'
        AND lower(substring(safe_display_filename from '\.([^.]+)$')) =
            lower(substring(original_filename from '\.([^.]+)$'))),
    CONSTRAINT ck_file_assets_storage_key_not_blank CHECK (btrim(storage_key) <> ''),
    CONSTRAINT ck_file_assets_storage_key_opaque CHECK (
        storage_key ~ '^files/[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$'),
    CONSTRAINT ck_file_assets_storage_key_not_original_filename
        CHECK (lower(storage_key) <> lower(btrim(original_filename))),
    CONSTRAINT ck_file_assets_content_type_not_blank CHECK (btrim(content_type) <> ''),
    CONSTRAINT ck_file_assets_content_type_valid CHECK (
        content_type ~ '^[a-z0-9!#$&^_.+-]+/[a-z0-9!#$&^_.+-]+$'),
    CONSTRAINT ck_file_assets_content_type_matches_extension CHECK (
        CASE lower(substring(original_filename from '\.([^.]+)$'))
            WHEN 'png' THEN content_type = 'image/png'
            WHEN 'jpg' THEN content_type = 'image/jpeg'
            WHEN 'jpeg' THEN content_type = 'image/jpeg'
            WHEN 'webp' THEN content_type = 'image/webp'
            WHEN 'gif' THEN content_type = 'image/gif'
            WHEN 'pdf' THEN content_type = 'application/pdf'
            WHEN 'doc' THEN content_type = 'application/msword'
            WHEN 'docx' THEN content_type =
                'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
            WHEN 'xls' THEN content_type = 'application/vnd.ms-excel'
            WHEN 'xlsx' THEN content_type =
                'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
            WHEN 'csv' THEN content_type IN ('text/csv', 'application/csv')
            WHEN 'txt' THEN content_type = 'text/plain'
            WHEN 'bin' THEN content_type = 'application/octet-stream'
            ELSE FALSE
        END),
    CONSTRAINT ck_file_assets_size_non_negative CHECK (size_bytes >= 0),
    CONSTRAINT ck_file_assets_purpose_valid CHECK (purpose IN (
        'MENU_IMAGE', 'BRAND_IMAGE', 'BANNER_IMAGE', 'CV', 'EMPLOYEE_DOCUMENT',
        'LEGAL_ENTITY_CERTIFICATE', 'CONTENT_IMAGE', 'OTHER')),
    CONSTRAINT ck_file_assets_scan_status_valid CHECK (scan_status IN (
        'PENDING', 'CLEAN', 'INFECTED', 'FAILED')),
    CONSTRAINT ck_file_assets_status_valid CHECK (status IN (
        'PENDING', 'ACTIVE', 'QUARANTINED', 'REJECTED', 'DELETED')),
    CONSTRAINT ck_file_assets_lifecycle_consistent CHECK (
        (status <> 'PENDING' OR scan_status = 'PENDING')
        AND (status <> 'ACTIVE' OR scan_status = 'CLEAN')
        AND (status <> 'QUARANTINED' OR scan_status = 'FAILED')
        AND (status <> 'REJECTED' OR scan_status = 'INFECTED')),
    CONSTRAINT ck_file_assets_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_file_assets_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_file_assets_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_file_assets_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_file_assets_company_purpose_status
    ON file_assets (ikal_company_id, purpose, status);
CREATE INDEX ix_file_assets_legal_entity_id ON file_assets (legal_entity_id);
CREATE INDEX ix_file_assets_brand_id ON file_assets (brand_id);
CREATE INDEX ix_file_assets_uploaded_by ON file_assets (uploaded_by);
CREATE INDEX ix_file_assets_uploaded_at ON file_assets (uploaded_at DESC);
CREATE INDEX ix_file_assets_deleted_at ON file_assets (deleted_at);
