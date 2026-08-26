INSERT INTO permissions (
    code, domain, resource, action, description_en, description_ar
)
VALUES (
    'audit.security_event.resolve', 'audit', 'security_event', 'resolve',
    'Resolve security events', 'معالجة الأحداث الأمنية'
)
ON CONFLICT (code) DO UPDATE SET
    domain = EXCLUDED.domain,
    resource = EXCLUDED.resource,
    action = EXCLUDED.action,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    updated_at = now();

INSERT INTO role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM roles role
JOIN permissions permission ON permission.code = 'audit.security_event.resolve'
WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
  AND lower(role.code) IN ('system.admin', 'system_admin', 'dev_super_admin', 'dev.full.access')
ON CONFLICT (role_id, permission_id) DO NOTHING;

ALTER TABLE security_events
    ADD COLUMN resolution_reason VARCHAR(500);

CREATE OR REPLACE FUNCTION protect_security_events_append_only()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        IF (to_jsonb(NEW) - ARRAY['status', 'resolved_at', 'resolved_by', 'resolution_reason'])
                IS DISTINCT FROM
           (to_jsonb(OLD) - ARRAY['status', 'resolved_at', 'resolved_by', 'resolution_reason']) THEN
            RAISE EXCEPTION 'security_events are append-only except resolution fields';
        END IF;
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'security_events are append-only except resolution fields';
END;
$$;

UPDATE security_events
SET resolution_reason = 'Resolved before reason capture'
WHERE resolved_at IS NOT NULL AND resolution_reason IS NULL;

ALTER TABLE security_events
    ADD CONSTRAINT ck_security_events_resolution_reason_together CHECK (
        (resolved_at IS NULL AND resolved_by IS NULL AND resolution_reason IS NULL)
        OR
        (resolved_at IS NOT NULL AND resolved_by IS NOT NULL
            AND length(btrim(resolution_reason)) BETWEEN 3 AND 500)
    );
