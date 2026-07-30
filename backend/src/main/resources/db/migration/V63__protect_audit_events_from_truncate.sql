CREATE TRIGGER trg_audit_events_prevent_truncate
    BEFORE TRUNCATE ON audit_events
    FOR EACH STATEMENT
    EXECUTE FUNCTION prevent_audit_events_mutation();
