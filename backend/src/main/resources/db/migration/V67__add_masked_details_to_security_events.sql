ALTER TABLE security_events
    ADD COLUMN details_json JSONB,
    ADD CONSTRAINT ck_security_events_details_json_object
        CHECK (details_json IS NULL OR jsonb_typeof(details_json) = 'object');
