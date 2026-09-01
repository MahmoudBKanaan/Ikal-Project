-- Carrier management, automatic delivery assignment, and durable WhatsApp dispatch.
ALTER TABLE delivery_couriers
    ADD COLUMN whatsapp_number VARCHAR(16),
    ADD COLUMN vehicle_type VARCHAR(20) NOT NULL DEFAULT 'OTHER',
    ADD COLUMN vehicle_registration VARCHAR(50),
    ADD COLUMN notes VARCHAR(1000),
    ADD COLUMN auto_assignment_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN assignment_priority INTEGER NOT NULL DEFAULT 100,
    ADD COLUMN max_active_deliveries INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN last_assigned_at TIMESTAMPTZ;

WITH numbered AS (
    SELECT id, row_number() OVER (ORDER BY created_at, id) AS sequence
    FROM delivery_couriers
)
UPDATE delivery_couriers carrier
SET whatsapp_number = '+96659' || lpad(numbered.sequence::text, 7, '0')
FROM numbered
WHERE carrier.id = numbered.id AND carrier.whatsapp_number IS NULL;

ALTER TABLE delivery_couriers
    ALTER COLUMN whatsapp_number SET NOT NULL,
    DROP CONSTRAINT ck_delivery_courier_identity,
    ADD CONSTRAINT ck_delivery_carrier_whatsapp
        CHECK (whatsapp_number ~ '^\+[1-9][0-9]{7,14}$'),
    ADD CONSTRAINT ck_delivery_carrier_vehicle_type
        CHECK (vehicle_type IN ('MOTORCYCLE','CAR','VAN','BICYCLE','OTHER')),
    ADD CONSTRAINT ck_delivery_carrier_priority
        CHECK (assignment_priority BETWEEN 1 AND 1000),
    ADD CONSTRAINT ck_delivery_carrier_capacity
        CHECK (max_active_deliveries BETWEEN 1 AND 20);

CREATE UNIQUE INDEX uq_delivery_carrier_whatsapp
    ON delivery_couriers (ikal_company_id, whatsapp_number)
    WHERE deleted_at IS NULL;

CREATE TABLE delivery_carrier_assignment_policies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    outlet_id UUID NOT NULL REFERENCES outlets(id),
    auto_assignment_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    selection_strategy VARCHAR(40) NOT NULL DEFAULT 'LEAST_ACTIVE_THEN_PRIORITY',
    whatsapp_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    message_locale VARCHAR(2) NOT NULL DEFAULT 'ar',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_delivery_carrier_policy_outlet UNIQUE (ikal_company_id, outlet_id),
    CONSTRAINT ck_delivery_carrier_policy_strategy CHECK (
        selection_strategy IN ('LEAST_ACTIVE_THEN_PRIORITY','PRIORITY_THEN_LEAST_ACTIVE')),
    CONSTRAINT ck_delivery_carrier_policy_locale CHECK (message_locale IN ('ar','en')),
    CONSTRAINT ck_delivery_carrier_policy_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_delivery_carrier_policy_version CHECK (version >= 0)
);

INSERT INTO delivery_carrier_assignment_policies
    (ikal_company_id, outlet_id, auto_assignment_enabled, selection_strategy,
     whatsapp_enabled, message_locale, created_at, updated_at)
SELECT outlet.ikal_company_id, outlet.id, TRUE, 'LEAST_ACTIVE_THEN_PRIORITY',
       TRUE, 'ar', now(), now()
FROM outlets outlet
WHERE outlet.deleted_at IS NULL
ON CONFLICT (ikal_company_id, outlet_id) DO NOTHING;

CREATE TABLE delivery_carrier_zone_eligibility (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    carrier_id UUID NOT NULL REFERENCES delivery_couriers(id),
    zone_id UUID NOT NULL REFERENCES delivery_zones(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    CONSTRAINT uq_delivery_carrier_zone UNIQUE (carrier_id, zone_id)
);
CREATE INDEX ix_delivery_carrier_zone_lookup
    ON delivery_carrier_zone_eligibility (carrier_id, zone_id);

CREATE TABLE delivery_carrier_whatsapp_dispatches (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    delivery_id UUID NOT NULL REFERENCES deliveries(id),
    carrier_id UUID NOT NULL REFERENCES delivery_couriers(id),
    destination VARCHAR(16) NOT NULL,
    locale VARCHAR(2) NOT NULL,
    message TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    provider_message_id VARCHAR(255),
    last_error VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_delivery_carrier_dispatch_destination CHECK (destination ~ '^\+[1-9][0-9]{7,14}$'),
    CONSTRAINT ck_delivery_carrier_dispatch_locale CHECK (locale IN ('ar','en')),
    CONSTRAINT ck_delivery_carrier_dispatch_message CHECK (char_length(btrim(message)) BETWEEN 1 AND 4096),
    CONSTRAINT ck_delivery_carrier_dispatch_status CHECK (status IN ('PENDING','SENT','FAILED','CANCELLED')),
    CONSTRAINT ck_delivery_carrier_dispatch_attempts CHECK (attempt_count BETWEEN 0 AND 5),
    CONSTRAINT ck_delivery_carrier_dispatch_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_delivery_carrier_dispatch_state CHECK (
        (status = 'PENDING' AND sent_at IS NULL AND cancelled_at IS NULL)
        OR (status = 'FAILED' AND sent_at IS NULL AND cancelled_at IS NULL AND last_error IS NOT NULL)
        OR (status = 'SENT' AND sent_at IS NOT NULL AND cancelled_at IS NULL AND provider_message_id IS NOT NULL)
        OR (status = 'CANCELLED' AND sent_at IS NULL AND cancelled_at IS NOT NULL)),
    CONSTRAINT ck_delivery_carrier_dispatch_version CHECK (version >= 0)
);
CREATE INDEX ix_delivery_carrier_dispatch_pending
    ON delivery_carrier_whatsapp_dispatches (status, next_attempt_at, created_at)
    WHERE status IN ('PENDING','FAILED');
CREATE INDEX ix_delivery_carrier_dispatch_delivery
    ON delivery_carrier_whatsapp_dispatches (delivery_id, created_at DESC);

CREATE TABLE whatsapp_local_inbox (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    message_id UUID NOT NULL UNIQUE,
    recipient_reference_id UUID NOT NULL,
    destination VARCHAR(16) NOT NULL,
    template_code VARCHAR(100) NOT NULL,
    locale VARCHAR(2) NOT NULL,
    message TEXT NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_whatsapp_local_inbox_destination CHECK (destination ~ '^\+[1-9][0-9]{7,14}$'),
    CONSTRAINT ck_whatsapp_local_inbox_locale CHECK (locale IN ('ar','en')),
    CONSTRAINT ck_whatsapp_local_inbox_message CHECK (char_length(btrim(message)) BETWEEN 1 AND 4096)
);
