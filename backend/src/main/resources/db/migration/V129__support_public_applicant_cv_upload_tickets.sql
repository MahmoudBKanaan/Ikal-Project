-- SKB v3: public applicants have no app_user; authorize completion with a hashed capability.
ALTER TABLE file_upload_tickets
    ALTER COLUMN uploaded_by DROP NOT NULL,
    ADD COLUMN public_completion_token_hash VARCHAR(64);

ALTER TABLE file_upload_tickets
    ADD CONSTRAINT ck_file_upload_tickets_actor_or_public_token CHECK (
        (uploaded_by IS NOT NULL AND public_completion_token_hash IS NULL)
        OR (uploaded_by IS NULL AND public_completion_token_hash ~ '^[a-f0-9]{64}$'));
