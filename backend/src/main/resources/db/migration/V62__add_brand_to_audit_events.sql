ALTER TABLE audit_events
    ADD COLUMN brand_id UUID,
    ADD CONSTRAINT fk_audit_events_brand
        FOREIGN KEY (brand_id) REFERENCES brands(id);

CREATE INDEX ix_audit_events_brand_id_created_at
    ON audit_events (brand_id, created_at);
