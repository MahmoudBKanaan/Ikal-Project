-- SKB v3 §16.4: reject raw OTP values at the persistence boundary.
ALTER TABLE otp_verifications
    ADD CONSTRAINT ck_otp_verifications_otp_hash_encoded CHECK (
        otp_hash ~ '^\$argon2(id|i|d)\$.+'
        OR otp_hash ~ '^\$2[aby]\$.+'
        OR otp_hash ~ '^\{(argon2|bcrypt)\}.+'
    );
