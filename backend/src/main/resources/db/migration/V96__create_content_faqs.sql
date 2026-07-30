-- SKB v3 section 23.4: ordered bilingual frequently asked questions.
CREATE TABLE faqs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    question_en VARCHAR(1000) NOT NULL,
    question_ar VARCHAR(1000) NOT NULL,
    answer_en TEXT NOT NULL,
    answer_ar TEXT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_faqs_question_en_not_blank CHECK (btrim(question_en) <> ''),
    CONSTRAINT ck_faqs_question_ar_not_blank CHECK (btrim(question_ar) <> ''),
    CONSTRAINT ck_faqs_answer_en_not_blank CHECK (btrim(answer_en) <> ''),
    CONSTRAINT ck_faqs_answer_ar_not_blank CHECK (btrim(answer_ar) <> ''),
    CONSTRAINT ck_faqs_sort_order_non_negative CHECK (sort_order >= 0),
    CONSTRAINT ck_faqs_status_valid CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_faqs_updated_after_created CHECK (updated_at >= created_at),
    CONSTRAINT ck_faqs_deleted_by_requires_deleted_at
        CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL),
    CONSTRAINT ck_faqs_deleted_at_requires_deleted_by
        CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL),
    CONSTRAINT ck_faqs_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_faqs_status_sort_order ON faqs (status, sort_order);
CREATE INDEX ix_faqs_deleted_at ON faqs (deleted_at);
