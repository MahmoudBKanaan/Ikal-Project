package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import org.springframework.util.StringUtils;

/** Permanent National Address city. Customers cannot create or edit this record. */
@Entity
@Table(name = "saudi_cities")
public class SaudiCity extends BaseEntity {

    @Column(name = "official_code", nullable = false, unique = true, length = 32)
    private String officialCode;

    @Column(name = "region_official_code", length = 32)
    private String regionOfficialCode;

    @Column(name = "name_ar", nullable = false, length = 200)
    private String nameAr;

    @Column(name = "name_en", nullable = false, length = 200)
    private String nameEn;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LocationRecordStatus status;

    protected SaudiCity() {
    }

    public SaudiCity(String officialCode, String nameAr, String nameEn, String regionOfficialCode) {
        this.officialCode = requireText(officialCode, "officialCode", 32);
        this.regionOfficialCode = StringUtils.hasText(regionOfficialCode)
                ? regionOfficialCode.trim() : null;
        rename(nameAr, nameEn);
        this.status = LocationRecordStatus.ACTIVE;
    }

    public void rename(String nameAr, String nameEn) {
        this.nameAr = requireText(nameAr, "nameAr", 200);
        this.nameEn = requireText(nameEn, "nameEn", 200);
        this.normalizedSearchText = ArabicSearchNormalizer.normalizeBilingualName(
                this.nameAr, this.nameEn);
    }

    public void deactivate() {
        this.status = LocationRecordStatus.INACTIVE;
    }

    public boolean isActive() {
        return status == LocationRecordStatus.ACTIVE && !isDeleted();
    }

    public String localizedName(String locale) {
        return LocationLocales.isArabic(locale) ? nameAr : nameEn;
    }

    public String getOfficialCode() {
        return officialCode;
    }

    public String getRegionOfficialCode() {
        return regionOfficialCode;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNormalizedSearchText() {
        return normalizedSearchText;
    }

    public LocationRecordStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }

    public static SaudiCity requireActive(SaudiCity city) {
        Objects.requireNonNull(city, "city is required");
        if (!city.isActive()) {
            throw new IllegalArgumentException("city is inactive");
        }
        return city;
    }
}
