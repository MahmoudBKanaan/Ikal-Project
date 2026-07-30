-- SKB v3 section 22.2: customer-owned delivery addresses.
CREATE TABLE customer_addresses (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    label VARCHAR(100) NOT NULL,
    city VARCHAR(120) NOT NULL,
    district VARCHAR(120) NOT NULL,
    address_line VARCHAR(500) NOT NULL,
    latitude NUMERIC(9, 6),
    longitude NUMERIC(9, 6),
    default_address BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_customer_addresses_label_not_blank CHECK (btrim(label) <> ''),
    CONSTRAINT ck_customer_addresses_city_not_blank CHECK (btrim(city) <> ''),
    CONSTRAINT ck_customer_addresses_district_not_blank CHECK (btrim(district) <> ''),
    CONSTRAINT ck_customer_addresses_address_line_not_blank CHECK (btrim(address_line) <> ''),
    CONSTRAINT ck_customer_addresses_latitude_range
        CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_customer_addresses_longitude_range
        CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_customer_addresses_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_customer_addresses_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_customer_addresses_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_customer_addresses_customer_id
    ON customer_addresses (customer_id) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX uq_customer_addresses_one_default_per_customer
    ON customer_addresses (customer_id)
    WHERE default_address = true AND deleted_at IS NULL;
