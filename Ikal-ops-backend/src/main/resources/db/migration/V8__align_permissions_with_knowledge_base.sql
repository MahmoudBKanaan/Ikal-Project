ALTER TABLE permissions
    ADD COLUMN domain VARCHAR(80) NOT NULL,
    ADD COLUMN resource VARCHAR(80) NOT NULL,
    ADD COLUMN action VARCHAR(80) NOT NULL;

ALTER TABLE permissions
    ADD CONSTRAINT ck_permissions_domain_not_blank CHECK (btrim(domain) <> ''),
    ADD CONSTRAINT ck_permissions_resource_not_blank CHECK (btrim(resource) <> ''),
    ADD CONSTRAINT ck_permissions_action_not_blank CHECK (btrim(action) <> '');

CREATE INDEX ix_permissions_domain_resource_action ON permissions (domain, resource, action);
