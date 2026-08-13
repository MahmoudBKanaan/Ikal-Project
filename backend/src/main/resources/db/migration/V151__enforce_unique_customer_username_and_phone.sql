-- Serialize matching identifiers and reject every new duplicate. The trigger also supports
-- installations that contain historical duplicates, without deleting or rewriting customer data.
CREATE OR REPLACE FUNCTION enforce_active_customer_identifiers_unique()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.deleted_at IS NULL AND NEW.user_type = 'CUSTOMER' THEN
        PERFORM pg_advisory_xact_lock(
            hashtextextended('customer-username:' || lower(btrim(NEW.display_name)), 0));
        IF EXISTS (
            SELECT 1 FROM app_users other
            WHERE other.id <> NEW.id
              AND other.deleted_at IS NULL
              AND other.user_type = 'CUSTOMER'
              AND lower(btrim(other.display_name)) = lower(btrim(NEW.display_name))
        ) THEN
            RAISE unique_violation USING
                CONSTRAINT = 'uq_app_users_active_customer_display_name_ci',
                MESSAGE = 'Active customer username must be unique';
        END IF;

        IF NEW.phone IS NOT NULL THEN
            PERFORM pg_advisory_xact_lock(
                hashtextextended('customer-phone:' || NEW.phone, 0));
            IF EXISTS (
                SELECT 1 FROM app_users other
                WHERE other.id <> NEW.id
                  AND other.deleted_at IS NULL
                  AND other.user_type = 'CUSTOMER'
                  AND other.phone = NEW.phone
            ) THEN
                RAISE unique_violation USING
                    CONSTRAINT = 'uq_app_users_active_customer_phone',
                    MESSAGE = 'Active customer phone must be unique';
            END IF;
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_app_users_unique_customer_identifiers ON app_users;
CREATE TRIGGER trg_app_users_unique_customer_identifiers
    BEFORE INSERT OR UPDATE OF display_name, phone, user_type, deleted_at
    ON app_users
    FOR EACH ROW
    EXECUTE FUNCTION enforce_active_customer_identifiers_unique();

CREATE INDEX IF NOT EXISTS ix_app_users_active_customer_display_name_ci
    ON app_users (lower(btrim(display_name)))
    WHERE deleted_at IS NULL AND user_type = 'CUSTOMER';

CREATE INDEX IF NOT EXISTS ix_app_users_active_customer_phone
    ON app_users (phone)
    WHERE deleted_at IS NULL AND user_type = 'CUSTOMER' AND phone IS NOT NULL;
