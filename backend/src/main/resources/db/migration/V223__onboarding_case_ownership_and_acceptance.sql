ALTER TABLE onboarding_cases
    ADD COLUMN owner_user_id uuid,
    ADD COLUMN application_accepted boolean NOT NULL DEFAULT false;

UPDATE onboarding_cases
SET application_accepted = (application_id IS NULL)
WHERE application_accepted IS DISTINCT FROM (application_id IS NULL);

CREATE INDEX ix_onboarding_cases_owner_status
    ON onboarding_cases (ikal_company_id, owner_user_id, status)
    WHERE deleted_at IS NULL;
