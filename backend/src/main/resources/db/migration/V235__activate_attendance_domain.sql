-- IFM-43: preserve legacy generic rows for audit/backfill evidence, while making
-- dedicated attendance aggregates the only active source of truth.
ALTER TABLE attendance_shifts RENAME TO attendance_shift_legacy_documents;
ALTER TABLE attendance_records RENAME TO attendance_record_legacy_documents;
ALTER TABLE attendance_corrections RENAME TO attendance_correction_legacy_documents;
UPDATE management_document_domain_links SET target_table = 'attendance_record_legacy_documents'
WHERE family = 'ATTENDANCE_RECORD';
UPDATE management_document_domain_links SET target_table = 'attendance_correction_legacy_documents'
WHERE family = 'ATTENDANCE_CORRECTION';

CREATE TABLE attendance_shifts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    code VARCHAR(80) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255) NOT NULL,
    start_local_time TIME NOT NULL,
    end_local_time TIME NOT NULL,
    timezone VARCHAR(80) NOT NULL DEFAULT 'Asia/Riyadh',
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_attendance_shift_times CHECK (start_local_time <> end_local_time),
    CONSTRAINT ck_attendance_shift_timezone CHECK (timezone = 'Asia/Riyadh'),
    CONSTRAINT ck_attendance_shift_status CHECK (status IN ('ACTIVE','INACTIVE')),
    CONSTRAINT ck_attendance_shift_deleted CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE UNIQUE INDEX uq_attendance_shift_code ON attendance_shifts
    (ikal_company_id, lower(code)) WHERE deleted_at IS NULL;

INSERT INTO attendance_shifts
    (id, ikal_company_id, code, name_en, name_ar, start_local_time,
     end_local_time, timezone, status, created_at, created_by, updated_at, updated_by, version)
SELECT id, ikal_company_id, COALESCE(code, 'SHIFT-' || left(id::text, 8)), name_en, name_ar,
       COALESCE((attributes->>'start')::time, TIME '09:00'),
       COALESCE((attributes->>'end')::time, TIME '17:00'),
       'Asia/Riyadh', CASE WHEN status = 'INACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END,
       created_at, created_by, updated_at, updated_by, version
FROM attendance_shift_legacy_documents WHERE deleted_at IS NULL;

CREATE TABLE attendance_raw_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    shift_id UUID NOT NULL REFERENCES attendance_shifts(id),
    event_type VARCHAR(20) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(40) NOT NULL,
    actor_user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_attendance_raw_event_type CHECK (event_type IN ('CHECK_IN','CHECK_OUT')),
    CONSTRAINT ck_attendance_raw_event_source CHECK (source IN ('MANAGEMENT','DEVICE','SELF_SERVICE','IMPORT')),
    CONSTRAINT ck_attendance_raw_event_immutable CHECK (deleted_at IS NULL AND deleted_by IS NULL)
);
CREATE INDEX ix_attendance_raw_employee_time ON attendance_raw_events
    (ikal_company_id, employee_id, occurred_at);
CREATE OR REPLACE FUNCTION reject_attendance_raw_event_mutation() RETURNS trigger
LANGUAGE plpgsql AS $$ BEGIN
  RAISE EXCEPTION 'attendance raw events are immutable';
END $$;
CREATE TRIGGER trg_attendance_raw_events_immutable
  BEFORE UPDATE OR DELETE ON attendance_raw_events FOR EACH ROW
  EXECUTE FUNCTION reject_attendance_raw_event_mutation();

CREATE TABLE attendance_records (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    shift_id UUID NOT NULL REFERENCES attendance_shifts(id),
    work_date DATE NOT NULL,
    check_in_event_id UUID NOT NULL REFERENCES attendance_raw_events(id),
    check_out_event_id UUID REFERENCES attendance_raw_events(id),
    check_in_at TIMESTAMPTZ NOT NULL,
    check_out_at TIMESTAMPTZ,
    approved_correction_id UUID,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_attendance_record_status CHECK (status IN ('OPEN','CLOSED')),
    CONSTRAINT ck_attendance_record_order CHECK (check_out_at IS NULL OR check_out_at > check_in_at),
    CONSTRAINT ck_attendance_record_event_status CHECK (
      (status = 'OPEN' AND check_out_event_id IS NULL AND check_out_at IS NULL) OR
      (status = 'CLOSED' AND check_out_event_id IS NOT NULL AND check_out_at IS NOT NULL)),
    CONSTRAINT ck_attendance_record_deleted CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
CREATE UNIQUE INDEX uq_attendance_record_shift_day ON attendance_records
    (ikal_company_id, employee_id, shift_id, work_date) WHERE deleted_at IS NULL;
CREATE INDEX ix_attendance_record_company_day ON attendance_records
    (ikal_company_id, work_date DESC) WHERE deleted_at IS NULL;

CREATE TABLE attendance_corrections (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    attendance_record_id UUID NOT NULL REFERENCES attendance_records(id),
    proposed_check_in_at TIMESTAMPTZ,
    proposed_check_out_at TIMESTAMPTZ,
    request_reason VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    decided_by UUID,
    decided_at TIMESTAMPTZ,
    decision_reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by UUID,
    deleted_at TIMESTAMPTZ, deleted_by UUID, version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_attendance_correction_change CHECK (
      proposed_check_in_at IS NOT NULL OR proposed_check_out_at IS NOT NULL),
    CONSTRAINT ck_attendance_correction_status CHECK (status IN ('PENDING','APPROVED','REJECTED')),
    CONSTRAINT ck_attendance_correction_decision CHECK (
      (status = 'PENDING' AND decided_by IS NULL AND decided_at IS NULL AND decision_reason IS NULL) OR
      (status IN ('APPROVED','REJECTED') AND decided_by IS NOT NULL AND decided_at IS NOT NULL
       AND decision_reason IS NOT NULL)),
    CONSTRAINT ck_attendance_correction_deleted CHECK ((deleted_at IS NULL) = (deleted_by IS NULL))
);
ALTER TABLE attendance_records ADD CONSTRAINT fk_attendance_record_approved_correction
    FOREIGN KEY (approved_correction_id) REFERENCES attendance_corrections(id);
CREATE INDEX ix_attendance_correction_queue ON attendance_corrections
    (ikal_company_id, status, created_at) WHERE deleted_at IS NULL;

CREATE TABLE attendance_command_receipts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id),
    idempotency_key VARCHAR(128) NOT NULL,
    operation VARCHAR(80) NOT NULL,
    fingerprint CHAR(64) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_attendance_command_key UNIQUE (ikal_company_id, idempotency_key),
    CONSTRAINT ck_attendance_command_fingerprint CHECK (fingerprint ~ '^[0-9a-f]{64}$')
);

-- Old generic rows remain immutable and queryable for forensic migration review.
CREATE VIEW attendance_domain_migration_status AS
SELECT 'ATTENDANCE_SHIFT'::varchar AS family,
       (SELECT count(*) FROM attendance_shift_legacy_documents WHERE deleted_at IS NULL) AS source_rows,
       (SELECT count(*) FROM attendance_shifts WHERE deleted_at IS NULL) AS migrated_rows;
