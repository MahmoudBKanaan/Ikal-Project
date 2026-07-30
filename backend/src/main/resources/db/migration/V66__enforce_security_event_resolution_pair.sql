ALTER TABLE security_events
    ADD CONSTRAINT ck_security_events_resolution_fields_together
        CHECK ((resolved_at IS NULL) = (resolved_by IS NULL));
