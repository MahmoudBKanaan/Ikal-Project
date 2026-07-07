ALTER TABLE app_users
    DROP CONSTRAINT IF EXISTS ck_app_users_external_subject_not_blank;

ALTER TABLE app_users
    DROP COLUMN IF EXISTS full_name_ar;
