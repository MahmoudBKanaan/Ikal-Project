CREATE UNIQUE INDEX uq_salary_profiles_employee_start
    ON salary_profiles(ikal_company_id, employee_id, effective_from)
    WHERE deleted_at IS NULL;
