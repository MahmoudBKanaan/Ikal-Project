ALTER TABLE audit_events
    ADD CONSTRAINT fk_audit_events_ikal_company
        FOREIGN KEY (ikal_company_id) REFERENCES ikal_companies(id),
    ADD CONSTRAINT fk_audit_events_legal_entity
        FOREIGN KEY (legal_entity_id) REFERENCES legal_entities(id),
    ADD CONSTRAINT fk_audit_events_actor_user
        FOREIGN KEY (actor_user_id) REFERENCES app_users(id),
    ADD CONSTRAINT ck_audit_events_resource_type_not_blank
        CHECK (resource_type IS NULL OR btrim(resource_type) <> ''),
    ADD CONSTRAINT ck_audit_events_details_json_object
        CHECK (details_json IS NULL OR jsonb_typeof(details_json) = 'object');

ALTER TABLE security_events
    ADD CONSTRAINT ck_security_events_resolved_after_created
        CHECK (resolved_at IS NULL OR resolved_at >= created_at);
