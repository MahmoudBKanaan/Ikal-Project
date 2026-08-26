package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Permanent National Address neighborhood belonging to exactly one city. */
@Entity
@Table(name = "saudi_neighborhoods")
public class SaudiNeighborhood extends BaseEntity {

    @Column(name = "city_id", nullable = false)
    private UUID cityId;

    @Column(name = "official_code", nullable = false, unique = true, length = 32)
    private String officialCode;

    @Column(name = "name_ar", nullable = false, length = 200)
    private String nameAr;

    @Column(name = "name_en", nullable = false, length = 200)
    private String nameEn;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LocationRecordStatus status;

    protected SaudiNeighborhood() {
    }

    public SaudiNeighborhood(UUID cityId, String officialCode, String nameAr, String nameEn) {
        this.cityId = Objects.requireNonNull(cityId, "cityId is required");
        this.officialCode = requireText(officialCode, "officialCode", 32);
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

    public boolean belongsToCity(UUID cityId) {
        return this.cityId.equals(cityId);
    }

    public String localizedName(String locale) {
        return LocationLocales.isArabic(locale) ? nameAr : nameEn;
    }

    public UUID getCityId() {
        return cityId;
    }

    public String getOfficialCode() {
        return officialCode;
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
}
