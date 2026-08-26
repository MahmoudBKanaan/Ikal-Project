-- Customer-controlled Luqma push notifications. Preferences default to enabled.
CREATE TABLE customer_notification_preferences (
    customer_id UUID PRIMARY KEY REFERENCES customers(id),
    notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    preferred_locale VARCHAR(2) NOT NULL DEFAULT 'ar',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_customer_notification_locale CHECK (preferred_locale IN ('ar', 'en')),
    CONSTRAINT ck_customer_notification_preference_version CHECK (version >= 0),
    CONSTRAINT ck_customer_notification_preference_dates CHECK (updated_at >= created_at)
);

INSERT INTO customer_notification_preferences (customer_id)
SELECT id FROM customers WHERE deleted_at IS NULL
ON CONFLICT (customer_id) DO NOTHING;

CREATE TABLE customer_push_devices (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    expo_push_token VARCHAR(512) NOT NULL,
    platform VARCHAR(20) NOT NULL,
    locale VARCHAR(2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_registered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_customer_push_device_token UNIQUE (expo_push_token),
    CONSTRAINT ck_customer_push_device_platform CHECK (platform IN ('ANDROID', 'IOS')),
    CONSTRAINT ck_customer_push_device_locale CHECK (locale IN ('ar', 'en')),
    CONSTRAINT ck_customer_push_device_token CHECK (
        expo_push_token ~ '^ExponentPushToken\[[A-Za-z0-9_-]+\]$'
        OR expo_push_token ~ '^ExpoPushToken\[[A-Za-z0-9_-]+\]$'),
    CONSTRAINT ck_customer_push_device_version CHECK (version >= 0),
    CONSTRAINT ck_customer_push_device_dates CHECK (
        updated_at >= created_at AND last_registered_at >= created_at)
);

CREATE INDEX ix_customer_push_devices_customer_active
    ON customer_push_devices (customer_id, active) WHERE active = TRUE;

CREATE TABLE notification_push_deliveries (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    notification_id UUID NOT NULL REFERENCES notifications(id),
    push_device_id UUID NOT NULL REFERENCES customer_push_devices(id),
    status VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 1,
    provider_reference VARCHAR(255),
    last_error VARCHAR(1000),
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_notification_push_device UNIQUE (notification_id, push_device_id),
    CONSTRAINT ck_notification_push_delivery_status CHECK (
        status IN ('SENT', 'FAILED', 'SKIPPED')),
    CONSTRAINT ck_notification_push_delivery_attempts CHECK (attempts > 0),
    CONSTRAINT ck_notification_push_delivery_dates CHECK (updated_at >= created_at)
);

CREATE INDEX ix_notification_push_deliveries_status
    ON notification_push_deliveries (status, attempted_at);

INSERT INTO notification_templates (
    code, title_en, title_ar, body_en, body_ar, channel, status
) VALUES
    ('ORDER_PICKUP_READY_PUSH', 'Your order is ready', 'طلبك جاهز',
     'Your order is ready for pickup.', 'طلبك جاهز للاستلام.', 'PUSH', 'ACTIVE'),
    ('ORDER_OUT_FOR_DELIVERY_PUSH', 'Your order is on the way', 'طلبك في الطريق',
     'Your order has left the branch and is on the way.', 'غادر طلبك الفرع وهو في الطريق إليك.', 'PUSH', 'ACTIVE'),
    ('ORDER_COMPLETED_PUSH', 'Order completed', 'اكتمل طلبك',
     'Your order has been completed. Thank you for choosing Luqma.',
     'اكتمل طلبك. شكرًا لاختيارك لقمة.', 'PUSH', 'ACTIVE'),
    ('NEW_OFFER_PUSH', 'A new Luqma offer', 'عرض جديد من لقمة',
     'A new offer is now available in Luqma.', 'يوجد عرض جديد متاح الآن في لقمة.', 'PUSH', 'ACTIVE')
ON CONFLICT (code) DO NOTHING;
