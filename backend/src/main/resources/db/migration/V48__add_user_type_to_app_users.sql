-- SKB v3 §16.1 / §33: every application user has an explicit user category.
ALTER TABLE app_users
    ADD COLUMN user_type VARCHAR(50);

-- Existing operational users predate public/customer/employee/applicant identities.
UPDATE app_users
SET user_type = 'INTERNAL'
WHERE user_type IS NULL;

ALTER TABLE app_users
    ALTER COLUMN user_type SET NOT NULL,
    ADD CONSTRAINT ck_app_users_user_type_valid
        CHECK (user_type IN ('INTERNAL', 'CUSTOMER', 'EMPLOYEE', 'APPLICANT', 'SYSTEM'));
