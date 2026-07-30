-- SKB v3 §16.4: every OTP record owns its verification-attempt ceiling.
ALTER TABLE otp_verifications
    ADD COLUMN max_attempts INTEGER NOT NULL DEFAULT 5,
    ADD CONSTRAINT ck_otp_verifications_max_attempts_positive CHECK (max_attempts > 0),
    ADD CONSTRAINT ck_otp_verifications_attempts_within_maximum CHECK (attempts <= max_attempts);
