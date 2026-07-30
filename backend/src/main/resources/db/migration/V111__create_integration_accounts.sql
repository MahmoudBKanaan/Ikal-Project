-- SKB 28.2 / 34: scoped external accounts; credentials remain in an external secret store.
CREATE TABLE integration_accounts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    provider_id UUID NOT NULL REFERENCES integration_providers(id),
    legal_entity_id UUID REFERENCES legal_entities(id),
    brand_id UUID REFERENCES brands(id),
    external_account_id VARCHAR(255) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    credential_secret_ref VARCHAR(512) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_integration_accounts_provider_external
        UNIQUE (provider_id, external_account_id),
    CONSTRAINT ck_integration_accounts_external_id_not_blank
        CHECK (btrim(external_account_id) <> ''),
    CONSTRAINT ck_integration_accounts_display_name_not_blank CHECK (btrim(display_name) <> ''),
    CONSTRAINT ck_integration_accounts_secret_ref CHECK
        (credential_secret_ref ~ '^secret://[^[:space:]]+$'),
    CONSTRAINT ck_integration_accounts_status_valid
        CHECK (status IN ('ACTIVE','INACTIVE','ERROR')),
    CONSTRAINT ck_integration_accounts_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_integration_accounts_deleted_pair CHECK
        ((deleted_at IS NULL) = (deleted_by IS NULL)),
    CONSTRAINT ck_integration_accounts_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_integration_accounts_provider_id ON integration_accounts (provider_id);
CREATE INDEX ix_integration_accounts_legal_entity_id ON integration_accounts (legal_entity_id);
CREATE INDEX ix_integration_accounts_brand_id ON integration_accounts (brand_id);
CREATE INDEX ix_integration_accounts_status ON integration_accounts (status);
CREATE INDEX ix_integration_accounts_deleted_at ON integration_accounts (deleted_at);

ALTER TABLE platform_order_payloads
    ADD CONSTRAINT fk_platform_order_payloads_integration_account
    FOREIGN KEY (integration_account_id) REFERENCES integration_accounts(id);
