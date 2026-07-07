package com.ikal.ops.organization.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "legal_entities")
public class LegalEntity extends IkalScopedEntity {

    private static final String DEFAULT_COUNTRY_CODE = "SA";

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Column(name = "legal_name_en", nullable = false, length = 255)
    private String legalNameEn;

    @Column(name = "legal_name_ar", nullable = false, length = 255)
    private String legalNameAr;

    @Column(name = "commercial_registration_number", nullable = false, length = 80)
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

    public LegalEntity(
            UUID ikalCompanyId,
            UUID brandId,
            String legalNameEn,
            String legalNameAr,
            String commercialRegistrationNumber) {
        super(ikalCompanyId);
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.legalNameEn = requireText(legalNameEn, "legalNameEn is required");
        this.legalNameAr = requireText(legalNameAr, "legalNameAr is required");
        this.commercialRegistrationNumber =
                requireText(commercialRegistrationNumber, "commercialRegistrationNumber is required");
        this.countryCode = DEFAULT_COUNTRY_CODE;
        this.status = LegalEntityStatus.ACTIVE;
    }

    public void activate() {
        this.status = LegalEntityStatus.ACTIVE;
    }

    public void suspend(String reason) {
        requireText(reason, "reason is required");
        this.status = LegalEntityStatus.SUSPENDED;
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
        String normalizedCountryCode = requireText(countryCode, "countryCode is required").toUpperCase();
        if (normalizedCountryCode.length() != 2) {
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
