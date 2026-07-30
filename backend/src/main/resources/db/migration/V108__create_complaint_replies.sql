-- SKB v3 complaint reply history for management/customer conversations.
CREATE TABLE complaint_replies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    author_user_id UUID NOT NULL REFERENCES app_users(id),
    body TEXT NOT NULL,
    customer_visible BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_complaint_replies_body_not_blank CHECK (btrim(body) <> ''),
    CONSTRAINT ck_complaint_replies_body_length CHECK (char_length(body) <= 4000),
    CONSTRAINT ck_complaint_replies_body_no_control_chars CHECK (
        body !~ '[[:cntrl:]]')
);

CREATE INDEX ix_complaint_replies_complaint_created
    ON complaint_replies (complaint_id, created_at, id);
