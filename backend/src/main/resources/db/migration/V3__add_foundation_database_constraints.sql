-- Add database constraints for nonblank bilingual names (name_en / name_ar pairs).
ALTER TABLE ikal_companies
    ADD CONSTRAINT ck_ikal_companies_code_not_blank CHECK (btrim(code) <> ''),
    ADD CONSTRAINT ck_ikal_companies_name_en_not_blank CHECK (btrim(name_en) <> ''),
    ADD CONSTRAINT ck_ikal_companies_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    ADD CONSTRAINT ck_ikal_companies_country_code_length CHECK (char_length(country_code) = 2),
    ADD CONSTRAINT ck_ikal_companies_default_currency_length CHECK (char_length(default_currency) = 3),
    ADD CONSTRAINT ck_ikal_companies_status_not_blank CHECK (btrim(status) <> ''),
    ADD CONSTRAINT ck_ikal_companies_updated_after_created CHECK (updated_at >= created_at);

ALTER TABLE brands
    ADD CONSTRAINT ck_brands_brand_code_not_blank CHECK (btrim(brand_code) <> ''),
    ADD CONSTRAINT ck_brands_name_en_not_blank CHECK (btrim(name_en) <> ''),
    ADD CONSTRAINT ck_brands_name_ar_not_blank CHECK (btrim(name_ar) <> ''),
    ADD CONSTRAINT ck_brands_brand_type_not_blank CHECK (btrim(brand_type) <> ''),
    ADD CONSTRAINT ck_brands_status_not_blank CHECK (btrim(status) <> ''),
    ADD CONSTRAINT ck_brands_updated_after_created CHECK (updated_at >= created_at);

ALTER TABLE legal_entities
    ADD CONSTRAINT ck_legal_entities_legal_name_en_not_blank CHECK (btrim(legal_name_en) <> ''),
    ADD CONSTRAINT ck_legal_entities_commercial_registration_number_not_blank
        CHECK (btrim(commercial_registration_number) <> ''),
    ADD CONSTRAINT ck_legal_entities_country_code_length CHECK (char_length(country_code) = 2),
    ADD CONSTRAINT ck_legal_entities_status_not_blank CHECK (btrim(status) <> ''),
    ADD CONSTRAINT ck_legal_entities_updated_after_created CHECK (updated_at >= created_at);

ALTER TABLE app_users
    ADD CONSTRAINT ck_app_users_external_subject_not_blank CHECK (btrim(external_subject) <> ''),
    ADD CONSTRAINT ck_app_users_email_not_blank CHECK (btrim(email) <> ''),
    ADD CONSTRAINT ck_app_users_status_not_blank CHECK (btrim(status) <> ''),
    ADD CONSTRAINT ck_app_users_updated_after_created CHECK (updated_at >= created_at);

ALTER TABLE roles
    ADD CONSTRAINT ck_roles_code_not_blank CHECK (btrim(code) <> ''),
    ADD CONSTRAINT ck_roles_name_en_not_blank CHECK (btrim(name_en) <> ''),
    ADD CONSTRAINT ck_roles_status_not_blank CHECK (btrim(status) <> ''),
    ADD CONSTRAINT ck_roles_updated_after_created CHECK (updated_at >= created_at);

ALTER TABLE permissions
    ADD CONSTRAINT ck_permissions_code_not_blank CHECK (btrim(code) <> '');

ALTER TABLE audit_events
    ADD CONSTRAINT ck_audit_events_action_not_blank CHECK (btrim(action) <> '');

CREATE INDEX ix_brands_ikal_company_id ON brands (ikal_company_id);
CREATE INDEX ix_brands_status ON brands (status);
CREATE INDEX ix_legal_entities_ikal_company_id ON legal_entities (ikal_company_id);
CREATE INDEX ix_legal_entities_brand_id ON legal_entities (brand_id);
CREATE INDEX ix_legal_entities_status ON legal_entities (status);
CREATE INDEX ix_app_users_status ON app_users (status);
CREATE INDEX ix_roles_status ON roles (status);
CREATE INDEX ix_audit_events_ikal_company_id_created_at ON audit_events (ikal_company_id, created_at);
CREATE INDEX ix_audit_events_legal_entity_id_created_at ON audit_events (legal_entity_id, created_at);
CREATE INDEX ix_audit_events_actor_user_id_created_at ON audit_events (actor_user_id, created_at);
CREATE INDEX ix_audit_events_request_id ON audit_events (request_id);
