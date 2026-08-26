-- Append-only complaint lifecycle history for IFM-20 status projection.
CREATE TABLE complaint_status_history (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    from_status VARCHAR(50) NOT NULL,
    to_status VARCHAR(50) NOT NULL,
    changed_by UUID,
    reason VARCHAR(1000),
    changed_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_complaint_status_history_from CHECK (from_status IN (
        'OPEN', 'IN_REVIEW', 'WAITING_CUSTOMER', 'RESOLVED', 'REJECTED', 'CLOSED')),
    CONSTRAINT ck_complaint_status_history_to CHECK (to_status IN (
        'OPEN', 'IN_REVIEW', 'WAITING_CUSTOMER', 'RESOLVED', 'REJECTED', 'CLOSED')),
    CONSTRAINT ck_complaint_status_history_changed CHECK (from_status <> to_status),
    CONSTRAINT ck_complaint_status_history_reason CHECK (reason IS NULL OR btrim(reason) <> '')
);
CREATE INDEX ix_complaint_status_history_complaint_changed
    ON complaint_status_history (complaint_id, changed_at, id);

CREATE FUNCTION reject_complaint_status_history_mutation() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'complaint_status_history is append-only';
END $$;
CREATE TRIGGER trg_complaint_status_history_no_update
    BEFORE UPDATE ON complaint_status_history
    FOR EACH ROW EXECUTE FUNCTION reject_complaint_status_history_mutation();
CREATE TRIGGER trg_complaint_status_history_no_delete
    BEFORE DELETE ON complaint_status_history
    FOR EACH ROW EXECUTE FUNCTION reject_complaint_status_history_mutation();
CREATE TRIGGER trg_complaint_status_history_no_truncate
    BEFORE TRUNCATE ON complaint_status_history
    FOR EACH STATEMENT
    EXECUTE FUNCTION reject_complaint_status_history_mutation();
