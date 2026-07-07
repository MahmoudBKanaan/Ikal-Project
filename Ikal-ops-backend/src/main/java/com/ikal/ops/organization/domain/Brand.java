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
@Table(name = "brands")
public class Brand extends IkalScopedEntity {

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "brand_code", nullable = false, unique = true, length = 50)
    private String brandCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "brand_type", nullable = false, length = 50)
    private BrandType brandType;

    @Enumerated(EnumType.STRING)
    @Column(name = "positioning", length = 50)
    private BrandPositioning positioning;

    @Column(name = "description_en")
    private String descriptionEn;

    @Column(name = "description_ar")
    private String descriptionAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BrandStatus status;

    protected Brand() {
    }

    public Brand(UUID ikalCompanyId, String nameEn, String nameAr, String brandCode, BrandType brandType) {
        super(ikalCompanyId);
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.brandCode = requireText(brandCode, "brandCode is required");
        this.brandType = Objects.requireNonNull(brandType, "brandType is required");
        this.status = BrandStatus.ACTIVE;
    }

    public void activate() {
        this.status = BrandStatus.ACTIVE;
    }

    public void deactivate(String reason) {
        requireText(reason, "reason is required");
        this.status = BrandStatus.INACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changePositioning(BrandPositioning positioning) {
        this.positioning = positioning;
    }

    public void changeBrandType(BrandType brandType) {
        this.brandType = Objects.requireNonNull(brandType, "brandType is required");
    }

    public void updateDescription(String descriptionEn, String descriptionAr) {
        this.descriptionEn = optionalText(descriptionEn);
        this.descriptionAr = optionalText(descriptionAr);
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getBrandCode() {
        return brandCode;
    }

    public BrandType getBrandType() {
        return brandType;
    }

    public BrandPositioning getPositioning() {
        return positioning;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    public String getDescriptionAr() {
        return descriptionAr;
    }

    public BrandStatus getStatus() {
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
