-- KB §61.41: local/dev-only simulation control plane.
CREATE TABLE dev_control_state (
    singleton_id SMALLINT PRIMARY KEY DEFAULT 1 CHECK (singleton_id = 1),
    seed_version VARCHAR(40) NOT NULL,
    time_offset_seconds BIGINT NOT NULL DEFAULT 0,
    reset_generation BIGINT NOT NULL DEFAULT 0 CHECK (reset_generation >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO dev_control_state (singleton_id, seed_version) VALUES (1, 'flyway-v202');

CREATE TABLE dev_provider_faults (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    provider VARCHAR(120) NOT NULL,
    operation VARCHAR(160),
    mode VARCHAR(30) NOT NULL,
    remaining_calls INTEGER,
    reason VARCHAR(200) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NOT NULL REFERENCES app_users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_dev_fault_provider CHECK (provider ~ '^[A-Za-z][A-Za-z0-9_.:-]{0,119}$'),
    CONSTRAINT ck_dev_fault_operation CHECK (operation IS NULL OR operation ~ '^[A-Za-z][A-Za-z0-9_.:-]{0,159}$'),
    CONSTRAINT ck_dev_fault_mode CHECK (mode IN ('FAIL','TIMEOUT','DEAD_LETTER')),
    CONSTRAINT ck_dev_fault_remaining CHECK (remaining_calls IS NULL OR remaining_calls > 0),
    CONSTRAINT ck_dev_fault_reason CHECK (btrim(reason) <> '')
);
CREATE UNIQUE INDEX uq_dev_provider_fault_active
    ON dev_provider_faults (ikal_company_id, lower(provider), COALESCE(lower(operation), ''))
    WHERE active;

CREATE TABLE dev_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(100) NOT NULL,
    request_fingerprint CHAR(64) NOT NULL,
    response_json JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_dev_command_key UNIQUE (ikal_company_id, idempotency_key),
    CONSTRAINT ck_dev_command_key CHECK (idempotency_key ~ '^[A-Za-z0-9._:-]{8,128}$'),
    CONSTRAINT ck_dev_command_fingerprint CHECK (request_fingerprint ~ '^[0-9a-f]{64}$')
);

INSERT INTO permissions (code, domain, resource, action, description_en, description_ar)
VALUES ('system.dev.simulate', 'SYSTEM', 'DEV', 'SIMULATE',
        'Run local development simulations', 'تشغيل محاكاة بيئة التطوير المحلية')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'system.dev.simulate'
WHERE lower(role.code) = 'dev_super_admin'
  AND role.status = 'ACTIVE' AND role.deleted_at IS NULL
ON CONFLICT DO NOTHING;
