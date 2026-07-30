-- SKB v3 section 19.13: authoritative outlet-level menu-item availability.
CREATE TABLE branch_availabilities (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    available BOOLEAN NOT NULL,
    unavailable_reason_en VARCHAR(500),
    unavailable_reason_ar VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_branch_availabilities_item_outlet UNIQUE (menu_item_id, outlet_id),
    CONSTRAINT ck_branch_availabilities_reason_state CHECK (
        (available AND unavailable_reason_en IS NULL AND unavailable_reason_ar IS NULL)
        OR
        (NOT available
            AND unavailable_reason_en IS NOT NULL
            AND btrim(unavailable_reason_en) <> ''
            AND unavailable_reason_ar IS NOT NULL
            AND btrim(unavailable_reason_ar) <> '')),
    CONSTRAINT ck_branch_availabilities_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_branch_availabilities_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_branch_availabilities_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_branch_availabilities_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_branch_availabilities_outlet_available
    ON branch_availabilities (outlet_id, available);
CREATE INDEX ix_branch_availabilities_menu_item_id
    ON branch_availabilities (menu_item_id);
CREATE INDEX ix_branch_availabilities_deleted_at
    ON branch_availabilities (deleted_at);
