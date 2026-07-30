-- Complete SKB 20.4 append-only enforcement. TRUNCATE does not fire row-level DELETE triggers.
CREATE TRIGGER trg_order_status_history_no_truncate
    BEFORE TRUNCATE ON order_status_history
    FOR EACH STATEMENT
    EXECUTE FUNCTION reject_order_status_history_mutation();
