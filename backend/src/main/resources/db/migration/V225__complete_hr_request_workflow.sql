ALTER TABLE hr_requests ADD COLUMN decision_reason VARCHAR(2000);

UPDATE hr_requests SET decision_reason = 'Legacy reviewed request'
WHERE status IN ('APPROVED', 'REJECTED');

ALTER TABLE hr_requests ADD CONSTRAINT ck_hr_request_decision_reason CHECK (
    (status IN ('PENDING', 'CANCELLED') AND decision_reason IS NULL)
    OR (status IN ('APPROVED', 'REJECTED') AND btrim(decision_reason) <> '')
);

CREATE TABLE hr_request_history (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    hr_request_id UUID NOT NULL REFERENCES hr_requests(id),
    from_status VARCHAR(30),
    to_status VARCHAR(30) NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    actor_user_id UUID NOT NULL,
    reason VARCHAR(2000) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_hr_request_history_from CHECK (from_status IS NULL OR from_status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
    CONSTRAINT ck_hr_request_history_to CHECK (to_status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
    CONSTRAINT ck_hr_request_history_text CHECK (btrim(event_type) <> '' AND btrim(reason) <> ''),
    CONSTRAINT ck_hr_request_history_deleted_pair CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE INDEX ix_hr_request_history_order ON hr_request_history(hr_request_id, occurred_at, id) WHERE deleted_at IS NULL;

INSERT INTO hr_request_history (ikal_company_id, hr_request_id, from_status, to_status, event_type, actor_user_id, reason, occurred_at, created_by)
SELECT ikal_company_id, id, NULL, 'PENDING', 'SUBMITTED', COALESCE(created_by, employee_id), 'Initial employee submission', created_at, created_by
FROM hr_requests;
