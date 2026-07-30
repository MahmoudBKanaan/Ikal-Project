-- SKB v3 §16.3: reject plaintext-like password material at the persistence boundary.
ALTER TABLE password_credentials
    ADD CONSTRAINT ck_password_credentials_password_hash_encoded CHECK (
        password_hash ~ '^\$argon2(id|i|d)\$.+'
        OR password_hash ~ '^\$2[aby]\$.+'
        OR password_hash ~ '^\{(argon2|bcrypt|scrypt|pbkdf2)\}.+'
    );
