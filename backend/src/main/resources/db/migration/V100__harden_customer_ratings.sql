-- SKB v3 section 22.4: bound public review text and preserve moderation safety.
ALTER TABLE customer_ratings
    ADD CONSTRAINT ck_customer_ratings_comment_length
        CHECK (comment IS NULL OR char_length(comment) <= 4000),
    ADD CONSTRAINT ck_customer_ratings_comment_no_control_chars
        CHECK (comment IS NULL OR comment !~ '[[:cntrl:]]');
