-- SKB v3 section 22.5: bound public comment text and reject control characters.
ALTER TABLE customer_comments
    ADD CONSTRAINT ck_customer_comments_body_length CHECK (char_length(body) <= 4000),
    ADD CONSTRAINT ck_customer_comments_body_no_control_chars CHECK (body !~ '[[:cntrl:]]');
