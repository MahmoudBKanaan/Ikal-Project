package com.ikal.ops.legalentity.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/**
 * Legal / tax / accounting identity (SKB v3 §18.2). Not equal to a brand.
 *
 * <p><strong>Ensure {@code legal_entities} has no mandatory brand relationship.</strong>
 * <strong>Ensure one legal entity can own multiple brands.</strong> Ownership is expressed by many
 * {@code brands.legal_entity_id} rows pointing at this entity (0..N). {@code brandId} is only a
 * legacy optional reverse link (V1 NOT NULL → V27 DROP NOT NULL), not identity (SKB §1.3).
 */
@Entity
@Table(name = "legal_entities")
public class LegalEntity extends IkalScopedEntity {

    private static final String DEFAULT_COUNTRY_CODE = "SA";

    /**
     * Legacy optional brand reverse-link.
     *
     * <p><strong>Ensure {@code legal_entities} has no mandatory brand relationship.</strong> Not
     * identity; not required for create/activate. JPA {@code nullable = true} matches PostgreSQL
     * after V27.
     */
    @Column(name = "brand_id", nullable = true, updatable = false)
    private UUID brandId;

    @Column(name = "legal_name_en", nullable = false, length = 255)
    private String legalNameEn;

    @Column(name = "legal_name_ar", nullable = false, length = 255)
    private String legalNameAr;

    @Column(name = "commercial_registration_number", length = 80)
    private String commercialRegistrationNumber;

    @Column(name = "vat_registration_number", length = 80)
    private String vatRegistrationNumber;

    @Column(name = "national_address")
    private String nationalAddress;

    @Column(name = "city", length = 120)
    private String city;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private LegalEntityStatus status;

    protected LegalEntity() {
    }

    /**
     * Creates a legal entity without a brand relationship (SKB §1.3 — no mandatory brand).
     */
    public LegalEntity(
            UUID ikalCompanyId,
            String legalNameEn,
            String legalNameAr,
            String commercialRegistrationNumber) {
        this(ikalCompanyId, null, legalNameEn, legalNameAr, commercialRegistrationNumber);
    }

    /**
     * Creates a legal entity with an optional legacy brand reverse-link.
     *
     * <p>{@code brandId} may be {@code null}. <strong>Ensure {@code legal_entities} has no
     * mandatory brand relationship.</strong> Ownership of brands uses {@code
     * brands.legal_entity_id}, not this field as identity.
     */
    public LegalEntity(
            UUID ikalCompanyId,
            UUID brandId,
            String legalNameEn,
            String legalNameAr,
            String commercialRegistrationNumber) {
        super(ikalCompanyId);
        // Ensure legal_entities has no mandatory brand relationship (SKB §1.3 / §18.2).
        this.brandId = brandId;
        this.legalNameEn = requireText(legalNameEn, "legalNameEn is required");
        this.legalNameAr = requireText(legalNameAr, "legalNameAr is required");
        this.commercialRegistrationNumber = optionalText(commercialRegistrationNumber);
        this.countryCode = DEFAULT_COUNTRY_CODE;
        this.status = LegalEntityStatus.ACTIVE;
    }

    /**
     * Returns {@code true} when this legal entity has no legacy brand reverse-link.
     */
    public boolean hasNoBrandLink() {
        return brandId == null;
    }

    public void activate() {
        changeStatus(LegalEntityStatus.ACTIVE, null);
    }

    public void suspend(String reason) {
        changeStatus(LegalEntityStatus.SUSPENDED, reason);
    }

    public void changeStatus(LegalEntityStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == LegalEntityStatus.SUSPENDED) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Legal entity cannot transition from " + status + " to " + target);
        }
        this.status = target;
    }

    public void updateVatNumber(String vatRegistrationNumber) {
        this.vatRegistrationNumber = optionalText(vatRegistrationNumber);
    }

    public void updateNationalAddress(String nationalAddress) {
        this.nationalAddress = optionalText(nationalAddress);
    }

    public void rename(String legalNameEn, String legalNameAr) {
        this.legalNameEn = requireText(legalNameEn, "legalNameEn is required");
        this.legalNameAr = requireText(legalNameAr, "legalNameAr is required");
    }

    public void changeCity(String city) {
        this.city = optionalText(city);
    }

    public void changeCountryCode(String countryCode) {
        String normalizedCountryCode =
                requireText(countryCode, "countryCode is required").toUpperCase(Locale.ROOT);
        if (!normalizedCountryCode.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("countryCode must be a 2-letter ISO code");
        }
        this.countryCode = normalizedCountryCode;
    }

    public boolean belongsToBrand(UUID brandId) {
        return this.brandId != null && this.brandId.equals(brandId);
    }

    public UUID getBrandId() {
        return brandId;
    }

    public String getLegalNameEn() {
        return legalNameEn;
    }

    public String getLegalNameAr() {
        return legalNameAr;
    }

    public String getCommercialRegistrationNumber() {
        return commercialRegistrationNumber;
    }

    public String getVatRegistrationNumber() {
        return vatRegistrationNumber;
    }

    public String getNationalAddress() {
        return nationalAddress;
    }

    public String getCity() {
        return city;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public LegalEntityStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
