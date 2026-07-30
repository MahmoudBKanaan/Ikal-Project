-- SKB v3 §16.4: terminal OTP states and attempt counts must remain consistent.
ALTER TABLE otp_verifications
    ADD CONSTRAINT ck_otp_verifications_status_attempts_consistent CHECK (
        (status = 'LOCKED' AND attempts = max_attempts)
        OR (status <> 'LOCKED' AND attempts < max_attempts)
    );
