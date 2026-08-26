-- Activate the KB delivery aggregate. management_documents remains historical only.

INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES ('delivery.read', 'delivery', 'delivery', 'read',
        'Read delivery zones, couriers and deliveries', 'عرض مناطق ومندوبي وعمليات التوصيل')
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain, resource = EXCLUDED.resource, action = EXCLUDED.action,
    description_en = EXCLUDED.description_en, description_ar = EXCLUDED.description_ar;

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'delivery.read'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND role.code IN ('ceo', 'dev_super_admin', 'operations_manager', 'system_admin')
ON CONFLICT (role_id, permission_id) DO NOTHING;

CREATE TABLE delivery_zones (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    code VARCHAR(80) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    geometry_type VARCHAR(20) NOT NULL,
    center_latitude NUMERIC(9,6),
    center_longitude NUMERIC(9,6),
    radius_km NUMERIC(8,3),
    geo_json TEXT,
    delivery_fee NUMERIC(19,4) NOT NULL,
    minimum_order NUMERIC(19,4) NOT NULL,
    estimated_minutes INTEGER NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_delivery_zone_geometry CHECK (geometry_type IN ('RADIUS','POLYGON')),
    CONSTRAINT ck_delivery_zone_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_delivery_zone_money CHECK (delivery_fee >= 0 AND minimum_order >= 0),
    CONSTRAINT ck_delivery_zone_estimate CHECK (estimated_minutes BETWEEN 1 AND 1440),
    CONSTRAINT ck_delivery_zone_coordinates CHECK (
        (center_latitude IS NULL OR center_latitude BETWEEN -90 AND 90)
        AND (center_longitude IS NULL OR center_longitude BETWEEN -180 AND 180)),
    CONSTRAINT ck_delivery_zone_shape CHECK (
        (geometry_type = 'RADIUS' AND center_latitude IS NOT NULL AND center_longitude IS NOT NULL AND radius_km > 0 AND geo_json IS NULL)
        OR (geometry_type = 'POLYGON' AND geo_json IS NOT NULL AND btrim(geo_json) <> '' AND radius_km IS NULL)),
    CONSTRAINT ck_delivery_zone_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_delivery_zone_version CHECK (version >= 0)
);
CREATE UNIQUE INDEX uq_delivery_zone_code ON delivery_zones (ikal_company_id, lower(code)) WHERE deleted_at IS NULL;
CREATE INDEX ix_delivery_zone_outlet ON delivery_zones (ikal_company_id, outlet_id, status) WHERE deleted_at IS NULL;

CREATE TABLE delivery_couriers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    employee_id UUID REFERENCES employees(id),
    user_id UUID REFERENCES app_users(id),
    code VARCHAR(80) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    availability VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_delivery_courier_identity CHECK (employee_id IS NOT NULL OR user_id IS NOT NULL),
    CONSTRAINT ck_delivery_courier_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_delivery_courier_availability CHECK (availability IN ('AVAILABLE','ASSIGNED','OFFLINE')),
    CONSTRAINT ck_delivery_courier_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_delivery_courier_version CHECK (version >= 0)
);
CREATE UNIQUE INDEX uq_delivery_courier_code ON delivery_couriers (ikal_company_id, lower(code)) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX uq_delivery_courier_employee ON delivery_couriers (ikal_company_id, employee_id) WHERE deleted_at IS NULL AND employee_id IS NOT NULL;
CREATE UNIQUE INDEX uq_delivery_courier_user ON delivery_couriers (ikal_company_id, user_id) WHERE deleted_at IS NULL AND user_id IS NOT NULL;
CREATE INDEX ix_delivery_courier_outlet ON delivery_couriers (ikal_company_id, outlet_id, status, availability) WHERE deleted_at IS NULL;

CREATE TABLE deliveries (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    zone_id UUID REFERENCES delivery_zones(id),
    courier_id UUID REFERENCES delivery_couriers(id),
    status VARCHAR(30) NOT NULL,
    estimated_delivery_at TIMESTAMPTZ,
    picked_up_at TIMESTAMPTZ,
    out_for_delivery_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    failed_at TIMESTAMPTZ,
    failure_reason VARCHAR(500),
    latest_latitude NUMERIC(9,6),
    latest_longitude NUMERIC(9,6),
    latest_location_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_delivery_order UNIQUE (order_id),
    CONSTRAINT ck_delivery_status CHECK (status IN ('UNASSIGNED','ASSIGNED','PICKED_UP','OUT_FOR_DELIVERY','DELIVERED','FAILED')),
    CONSTRAINT ck_delivery_location CHECK (
        (latest_latitude IS NULL AND latest_longitude IS NULL AND latest_location_at IS NULL)
        OR (latest_latitude BETWEEN -90 AND 90 AND latest_longitude BETWEEN -180 AND 180 AND latest_location_at IS NOT NULL)),
    CONSTRAINT ck_delivery_failure CHECK ((status = 'FAILED') = (failed_at IS NOT NULL AND failure_reason IS NOT NULL)),
    CONSTRAINT ck_delivery_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_delivery_version CHECK (version >= 0)
);
CREATE INDEX ix_delivery_board ON deliveries (ikal_company_id, outlet_id, status, created_at DESC) WHERE deleted_at IS NULL;

CREATE TABLE delivery_status_history (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    delivery_id UUID NOT NULL REFERENCES deliveries(id),
    from_status VARCHAR(30),
    to_status VARCHAR(30) NOT NULL,
    actor_user_id UUID,
    reason VARCHAR(500),
    latitude NUMERIC(9,6),
    longitude NUMERIC(9,6),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_delivery_status_history ON delivery_status_history (delivery_id, changed_at, id);

CREATE TABLE delivery_location_updates (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    delivery_id UUID NOT NULL REFERENCES deliveries(id),
    courier_id UUID NOT NULL REFERENCES delivery_couriers(id),
    latitude NUMERIC(9,6) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude NUMERIC(9,6) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    recorded_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    actor_user_id UUID
);
CREATE INDEX ix_delivery_locations ON delivery_location_updates (delivery_id, recorded_at DESC, id DESC);

CREATE TABLE delivery_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(80) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_delivery_command_key UNIQUE (ikal_company_id, idempotency_key)
);

-- Promote the temporary seeded zone into the domain table. The source row remains only as history.
INSERT INTO delivery_zones (
    id, ikal_company_id, outlet_id, code, name_en, name_ar, geometry_type,
    center_latitude, center_longitude, radius_km, delivery_fee, minimum_order,
    estimated_minutes, currency, status, created_at, created_by, updated_at, updated_by, version)
SELECT document.id, document.ikal_company_id, outlet.id, document.code,
       document.name_en, document.name_ar, 'RADIUS', outlet.latitude, outlet.longitude,
       COALESCE((document.attributes->>'radiusKm')::numeric, 5),
       COALESCE(document.amount, 0), 0, 30, document.currency, 'ACTIVE',
       document.created_at, document.created_by, document.updated_at, document.updated_by, document.version
FROM management_documents document
JOIN LATERAL (
    SELECT candidate.* FROM outlets candidate
    WHERE candidate.ikal_company_id = document.ikal_company_id
      AND candidate.brand_id = document.brand_id AND candidate.deleted_at IS NULL
    ORDER BY candidate.is_default DESC, candidate.created_at ASC LIMIT 1
) outlet ON true
WHERE document.family = 'DELIVERY_ZONE' AND document.deleted_at IS NULL
ON CONFLICT DO NOTHING;

-- Every existing delivery order gets an explicit delivery aggregate; no UI-side synthesis.
INSERT INTO deliveries (id, ikal_company_id, order_id, outlet_id, zone_id, status,
                        estimated_delivery_at, created_at, updated_at)
SELECT md5('delivery-' || orders.id::text)::uuid, orders.ikal_company_id, orders.id, orders.outlet_id,
       (SELECT zone.id FROM delivery_zones zone
        WHERE zone.ikal_company_id = orders.ikal_company_id AND zone.outlet_id = orders.outlet_id
          AND zone.status = 'ACTIVE' AND zone.deleted_at IS NULL ORDER BY zone.created_at LIMIT 1),
       CASE orders.status WHEN 'OUT_FOR_DELIVERY' THEN 'OUT_FOR_DELIVERY'
            WHEN 'COMPLETED' THEN 'DELIVERED' ELSE 'UNASSIGNED' END,
       CASE WHEN orders.placed_at IS NULL THEN NULL ELSE orders.placed_at + interval '60 minutes' END,
       orders.created_at, orders.updated_at
FROM orders
WHERE orders.order_type = 'DELIVERY' AND orders.outlet_id IS NOT NULL AND orders.deleted_at IS NULL
ON CONFLICT (order_id) DO NOTHING;
