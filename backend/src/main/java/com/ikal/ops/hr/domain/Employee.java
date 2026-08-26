package com.ikal.ops.hr.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** Sensitive company-scoped employee aggregate defined by SKB v3 section 25.1. */
@Entity
@Table(name = "employees")
public class Employee extends IkalScopedEntity {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9-]+(?:\\.[A-Z0-9-]+)+$",
            Pattern.CASE_INSENSITIVE);

    @Column(name = "legal_entity_id")
    private UUID legalEntityId;

    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "employee_number", nullable = false, length = 100)
    private String employeeNumber;

    @Column(name = "full_name_en", nullable = false, length = 255)
    private String fullNameEn;

    @Column(name = "full_name_ar", nullable = false, length = 255)
    private String fullNameAr;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Column(name = "phone", nullable = false, length = 50)
    private String phone;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private EmployeeStatus status;

    protected Employee() {
    }

    public Employee(UUID ikalCompanyId, UUID legalEntityId, UUID brandId,
            String employeeNumber, String fullNameEn, String fullNameAr,
            String phone, String email, LocalDate hireDate) {
        super(ikalCompanyId);
        this.legalEntityId = legalEntityId;
        this.brandId = brandId;
        this.employeeNumber = requireText(employeeNumber, "employeeNumber", 100);
        this.fullNameEn = requireText(fullNameEn, "fullNameEn", 255);
        this.fullNameAr = requireText(fullNameAr, "fullNameAr", 255);
        this.phone = requirePhone(phone);
        this.email = normalizeEmail(email);
        this.hireDate = Objects.requireNonNull(hireDate, "hireDate is required");
        this.status = EmployeeStatus.ACTIVE;
        refreshNormalizedSearchText();
    }

    /** Updates mutable HR profile fields atomically; company, number and lifecycle stay server owned. */
    public void update(UUID legalEntityId, UUID brandId, String fullNameEn, String fullNameAr,
            String phone, String email, LocalDate hireDate) {
        String validNameEn = requireText(fullNameEn, "fullNameEn", 255);
        String validNameAr = requireText(fullNameAr, "fullNameAr", 255);
        String validPhone = requirePhone(phone);
        String validEmail = normalizeEmail(email);
        LocalDate validHireDate = Objects.requireNonNull(hireDate, "hireDate is required");
        this.legalEntityId = legalEntityId;
        this.brandId = brandId;
        this.fullNameEn = validNameEn;
        this.fullNameAr = validNameAr;
        this.phone = validPhone;
        this.email = validEmail;
        this.hireDate = validHireDate;
        refreshNormalizedSearchText();
    }

    public UUID getLegalEntityId() { return legalEntityId; }
    public UUID getBrandId() { return brandId; }
    public String getEmployeeNumber() { return employeeNumber; }
    @JsonIgnore public String getFullNameEn() { return fullNameEn; }
    @JsonIgnore public String getFullNameAr() { return fullNameAr; }
    @JsonIgnore public String getNormalizedSearchText() { return normalizedSearchText; }
    @JsonIgnore public String getPhone() { return phone; }
    @JsonIgnore public String getEmail() { return email; }
    public LocalDate getHireDate() { return hireDate; }
    public EmployeeStatus getStatus() { return status; }

    public void terminate() {
        if (status == EmployeeStatus.TERMINATED) return;
        status = EmployeeStatus.TERMINATED;
    }

    public void refreshNormalizedSearchText() {
        normalizedSearchText = ArabicSearchNormalizer.normalizeForSearch(
                fullNameAr + " " + fullNameEn + " " + employeeNumber);
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maximumLength
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }

    private static String normalizeEmail(String value) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 255
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)
                || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("email is invalid");
        }
        return normalized;
    }

    private static String requirePhone(String value) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException("phone is required");
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 50
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("phone is invalid");
        }
        int digits = 0;
        for (int offset = 0; offset < normalized.length(); ) {
            int codePoint = normalized.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if ((codePoint >= '0' && codePoint <= '9')
                    || (codePoint >= 0x0660 && codePoint <= 0x0669)
                    || (codePoint >= 0x06F0 && codePoint <= 0x06F9)) {
                digits++;
            } else if (codePoint != '+' && codePoint != '-' && codePoint != ' '
                    && codePoint != '.' && codePoint != '(' && codePoint != ')') {
                throw new IllegalArgumentException("phone is invalid");
            }
        }
        if (normalized.indexOf('+') > 0 || normalized.indexOf('+') != normalized.lastIndexOf('+')
                || digits < 7 || digits > 15) {
            throw new IllegalArgumentException("phone is invalid");
        }
        return normalized;
    }
}
