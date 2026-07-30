-- SKB v3 section 22.6: customer and guest complaint lifecycle.
CREATE TABLE complaints (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id UUID REFERENCES customers(id),
    order_id UUID,
    brand_id UUID NOT NULL REFERENCES brands(id),
    category VARCHAR(50) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'OPEN',
    assigned_to UUID REFERENCES app_users(id),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_complaints_category_valid CHECK (category IN (
        'FOOD_QUALITY', 'ORDER_ACCURACY', 'DELIVERY', 'SERVICE',
        'PAYMENT', 'REFUND', 'OTHER')),
    CONSTRAINT ck_complaints_status_valid CHECK (status IN (
        'OPEN', 'IN_REVIEW', 'WAITING_CUSTOMER', 'RESOLVED', 'REJECTED', 'CLOSED')),
    CONSTRAINT ck_complaints_subject_not_blank CHECK (btrim(subject) <> ''),
    CONSTRAINT ck_complaints_subject_no_control_chars CHECK (
        subject !~ '[[:cntrl:]]'),
    CONSTRAINT ck_complaints_description_not_blank CHECK (btrim(description) <> ''),
    CONSTRAINT ck_complaints_description_length CHECK (char_length(description) <= 4000),
    CONSTRAINT ck_complaints_description_no_control_chars CHECK (
        description !~ '[[:cntrl:]]'),
    CONSTRAINT ck_complaints_closed_at CHECK (
        (status = 'CLOSED' AND closed_at IS NOT NULL)
        OR (status <> 'CLOSED' AND closed_at IS NULL)),
    CONSTRAINT ck_complaints_closed_after_created CHECK (
        closed_at IS NULL OR closed_at >= created_at),
    CONSTRAINT ck_complaints_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_complaints_soft_delete_pair CHECK (
        (deleted_at IS NULL AND deleted_by IS NULL)
        OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL)),
    CONSTRAINT ck_complaints_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_complaints_customer_created_at
    ON complaints (customer_id, created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_complaints_order_created_at
    ON complaints (order_id, created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_complaints_brand_status
    ON complaints (brand_id, status) WHERE deleted_at IS NULL;
CREATE INDEX ix_complaints_assigned_to_status
    ON complaints (assigned_to, status) WHERE deleted_at IS NULL;
