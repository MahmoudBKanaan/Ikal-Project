-- SKB v3 section 8.6: keep search-only normalized columns consistent even when
-- trusted migration/import tooling writes directly to PostgreSQL instead of JPA.

CREATE FUNCTION refresh_customer_normalized_search_text()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.normalized_search_text := ikal_normalize_arabic_search(NEW.full_name);
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_customers_refresh_normalized_search_text
    BEFORE INSERT OR UPDATE OF full_name ON customers
    FOR EACH ROW EXECUTE FUNCTION refresh_customer_normalized_search_text();

CREATE FUNCTION refresh_employee_normalized_search_text()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.normalized_search_text := ikal_normalize_arabic_search(
        concat_ws(' ', NEW.full_name_ar, NEW.full_name_en, NEW.employee_number));
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_employees_refresh_normalized_search_text
    BEFORE INSERT OR UPDATE OF full_name_ar, full_name_en, employee_number ON employees
    FOR EACH ROW EXECUTE FUNCTION refresh_employee_normalized_search_text();

CREATE FUNCTION refresh_complaint_normalized_search_text()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.normalized_search_text := ikal_normalize_arabic_search(
        concat_ws(' ', NEW.subject, NEW.description));
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_complaints_refresh_normalized_search_text
    BEFORE INSERT OR UPDATE OF subject, description ON complaints
    FOR EACH ROW EXECUTE FUNCTION refresh_complaint_normalized_search_text();

CREATE FUNCTION refresh_page_normalized_search_text()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.normalized_search_text := ikal_normalize_arabic_search(
        concat_ws(' ', NEW.title_ar, NEW.title_en, NEW.slug));
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_pages_refresh_normalized_search_text
    BEFORE INSERT OR UPDATE OF title_ar, title_en, slug ON pages
    FOR EACH ROW EXECUTE FUNCTION refresh_page_normalized_search_text();

CREATE FUNCTION refresh_menu_item_normalized_search_text()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.normalized_search_text := ikal_normalize_arabic_search(concat_ws(' ',
        NEW.display_name_ar, NEW.display_name_en, NEW.description_ar, NEW.description_en));
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_menu_items_refresh_normalized_search_text
    BEFORE INSERT OR UPDATE OF display_name_ar, display_name_en, description_ar, description_en
    ON menu_items FOR EACH ROW EXECUTE FUNCTION refresh_menu_item_normalized_search_text();
