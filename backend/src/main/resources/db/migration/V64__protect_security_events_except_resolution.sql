CREATE FUNCTION protect_security_events_append_only()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        IF (to_jsonb(NEW) - ARRAY['status', 'resolved_at', 'resolved_by'])
                IS DISTINCT FROM
           (to_jsonb(OLD) - ARRAY['status', 'resolved_at', 'resolved_by']) THEN
            RAISE EXCEPTION 'security_events are append-only except resolution fields';
        END IF;

        RETURN NEW;
    END IF;

    RAISE EXCEPTION 'security_events are append-only except resolution fields';
END;
$$;

CREATE TRIGGER trg_security_events_protect_update
    BEFORE UPDATE ON security_events
    FOR EACH ROW
    EXECUTE FUNCTION protect_security_events_append_only();

CREATE TRIGGER trg_security_events_prevent_delete
    BEFORE DELETE ON security_events
    FOR EACH ROW
    EXECUTE FUNCTION protect_security_events_append_only();

CREATE TRIGGER trg_security_events_prevent_truncate
    BEFORE TRUNCATE ON security_events
    FOR EACH STATEMENT
    EXECUTE FUNCTION protect_security_events_append_only();
