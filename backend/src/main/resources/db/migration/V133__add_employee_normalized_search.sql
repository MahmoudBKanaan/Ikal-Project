-- SKB v3 section 8.6: Arabic/English employee search uses a normalized, non-display key.
ALTER TABLE employees ADD COLUMN normalized_search_text TEXT;

UPDATE employees
SET normalized_search_text = ikal_normalize_arabic_search(
        full_name_ar || ' ' || full_name_en || ' ' || employee_number);

ALTER TABLE employees ALTER COLUMN normalized_search_text SET NOT NULL;

CREATE INDEX ix_employees_normalized_search_text
    ON employees (normalized_search_text) WHERE deleted_at IS NULL;
