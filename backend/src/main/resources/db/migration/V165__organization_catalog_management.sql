-- IFM organization catalog: brand destinations, outlet hours/exceptions/service
-- areas, kitchen stations, reusable specification groups, and the dedicated
-- menu.availability.manage permission required by the knowledge base.

CREATE TABLE brand_destinations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand_id UUID NOT NULL REFERENCES brands(id),
    destination_type VARCHAR(50) NOT NULL,
    url TEXT NOT NULL,
    label_en VARCHAR(255) NOT NULL,
    label_ar VARCHAR(255) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_brand_destinations_type_not_blank CHECK (btrim(destination_type) <> ''),
    CONSTRAINT ck_brand_destinations_url_not_blank CHECK (btrim(url) <> ''),
    CONSTRAINT ck_brand_destinations_label_en_not_blank CHECK (btrim(label_en) <> ''),
    CONSTRAINT ck_brand_destinations_label_ar_not_blank CHECK (btrim(label_ar) <> ''),
    CONSTRAINT ck_brand_destinations_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_brand_destinations_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_brand_destinations_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_brand_destinations_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_brand_destinations_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_brand_destinations_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_brand_destinations_brand_id ON brand_destinations (brand_id);
CREATE INDEX ix_brand_destinations_deleted_at ON brand_destinations (deleted_at);

CREATE TABLE outlet_operating_hours (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    day_of_week VARCHAR(16) NOT NULL,
    closed BOOLEAN NOT NULL DEFAULT FALSE,
    open_time TIME,
    close_time TIME,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_outlet_operating_hours_outlet_day UNIQUE (outlet_id, day_of_week),
    CONSTRAINT ck_outlet_operating_hours_day_valid CHECK (day_of_week IN (
        'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'
    )),
    CONSTRAINT ck_outlet_operating_hours_open_window CHECK (
        closed = TRUE OR (open_time IS NOT NULL AND close_time IS NOT NULL)
    ),
    CONSTRAINT ck_outlet_operating_hours_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_outlet_operating_hours_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_outlet_operating_hours_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_outlet_operating_hours_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_outlet_operating_hours_outlet_id ON outlet_operating_hours (outlet_id);

CREATE TABLE outlet_hour_exceptions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    exception_date DATE NOT NULL,
    closed BOOLEAN NOT NULL DEFAULT TRUE,
    open_time TIME,
    close_time TIME,
    reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_outlet_hour_exceptions_outlet_date UNIQUE (outlet_id, exception_date),
    CONSTRAINT ck_outlet_hour_exceptions_open_window CHECK (
        closed = TRUE OR (open_time IS NOT NULL AND close_time IS NOT NULL)
    ),
    CONSTRAINT ck_outlet_hour_exceptions_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_outlet_hour_exceptions_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_outlet_hour_exceptions_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_outlet_hour_exceptions_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_outlet_hour_exceptions_outlet_id ON outlet_hour_exceptions (outlet_id);

CREATE TABLE outlet_service_areas (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    city VARCHAR(120),
    area_type VARCHAR(50) NOT NULL DEFAULT 'CITY',
    radius_km NUMERIC(8, 3),
    center_latitude NUMERIC(9, 6),
    center_longitude NUMERIC(9, 6),
    geo_json TEXT,
    pickup_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    delivery_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    sales_channel_id UUID,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_outlet_service_areas_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_outlet_service_areas_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_outlet_service_areas_area_type_valid CHECK (area_type IN ('CITY', 'RADIUS', 'POLYGON')),
    CONSTRAINT ck_outlet_service_areas_radius_positive CHECK (radius_km IS NULL OR radius_km > 0),
    CONSTRAINT ck_outlet_service_areas_latitude_range
        CHECK (center_latitude IS NULL OR center_latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_outlet_service_areas_longitude_range
        CHECK (center_longitude IS NULL OR center_longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_outlet_service_areas_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_outlet_service_areas_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_outlet_service_areas_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_outlet_service_areas_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_outlet_service_areas_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_outlet_service_areas_outlet_id ON outlet_service_areas (outlet_id);
CREATE INDEX ix_outlet_service_areas_deleted_at ON outlet_service_areas (deleted_at);

CREATE TABLE kitchen_stations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    kitchen_id UUID NOT NULL REFERENCES kitchens(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_kitchen_stations_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_kitchen_stations_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_kitchen_stations_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_kitchen_stations_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_kitchen_stations_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_kitchen_stations_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_kitchen_stations_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_kitchen_stations_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_kitchen_stations_kitchen_id ON kitchen_stations (kitchen_id);
CREATE INDEX ix_kitchen_stations_deleted_at ON kitchen_stations (deleted_at);

CREATE TABLE specification_groups (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand_id UUID NOT NULL REFERENCES brands(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    required BOOLEAN NOT NULL DEFAULT FALSE,
    min_selections INTEGER NOT NULL DEFAULT 0,
    max_selections INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_specification_groups_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_specification_groups_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_specification_groups_min_non_negative CHECK (min_selections >= 0),
    CONSTRAINT ck_specification_groups_max_non_negative CHECK (max_selections >= 0),
    CONSTRAINT ck_specification_groups_selection_range CHECK (max_selections >= min_selections),
    CONSTRAINT ck_specification_groups_required_minimum CHECK (NOT required OR min_selections >= 1),
    CONSTRAINT ck_specification_groups_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_specification_groups_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_specification_groups_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_specification_groups_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_specification_groups_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_specification_groups_brand_status ON specification_groups (brand_id, status);
CREATE INDEX ix_specification_groups_deleted_at ON specification_groups (deleted_at);

CREATE TABLE specification_group_options (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    specification_group_id UUID NOT NULL REFERENCES specification_groups(id),
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    price_delta NUMERIC(19, 4) NOT NULL DEFAULT 0,
    sort_order INTEGER NOT NULL DEFAULT 0,
    default_option BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_specification_group_options_name_en_not_blank CHECK (btrim(name_en) <> ''),
    CONSTRAINT ck_specification_group_options_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    CONSTRAINT ck_specification_group_options_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_specification_group_options_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_specification_group_options_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_specification_group_options_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_specification_group_options_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_specification_group_options_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_specification_group_options_group_id ON specification_group_options (specification_group_id);
CREATE INDEX ix_specification_group_options_deleted_at ON specification_group_options (deleted_at);

CREATE TABLE menu_item_specification_groups (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    menu_item_id UUID NOT NULL REFERENCES menu_items(id),
    specification_group_id UUID NOT NULL REFERENCES specification_groups(id),
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_menu_item_specification_groups UNIQUE (menu_item_id, specification_group_id),
    CONSTRAINT ck_menu_item_specification_groups_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_menu_item_specification_groups_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_menu_item_specification_groups_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_menu_item_specification_groups_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_menu_item_specification_groups_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_menu_item_specification_groups_item ON menu_item_specification_groups (menu_item_id);
CREATE INDEX ix_menu_item_specification_groups_group ON menu_item_specification_groups (specification_group_id);

INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES
    (
        'menu.availability.manage',
        'menu',
        'availability',
        'manage',
        'Manage menu item availability',
        'إدارة توافر عناصر القائمة'
    )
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
JOIN permissions permission
    ON permission.code IN (
        'menu.price.manage',
        'menu.modifier.manage',
        'menu.availability.manage'
    )
JOIN permissions existing
    ON existing.code = 'menu.manage'
JOIN role_permissions granted
    ON granted.role_id = role.id
   AND granted.permission_id = existing.id
ON CONFLICT (role_id, permission_id) DO NOTHING;
