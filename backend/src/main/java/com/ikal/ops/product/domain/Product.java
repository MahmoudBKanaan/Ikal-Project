package com.ikal.ops.product.domain;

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

/** Reusable internal product/SKU identity owned by one Ikal company (SKB v3 §19.2). */
@Entity
@Table(name = "products")
public class Product extends IkalScopedEntity {

    @Column(name = "product_category_id")
    private UUID productCategoryId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "description_en", columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "description_ar", columnDefinition = "TEXT")
    private String descriptionAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 50)
    private ProductType productType;

    @Column(name = "base_unit", nullable = false, length = 50)
    private String baseUnit;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ProductStatus status;

    protected Product() {
    }

    public Product(
            UUID ikalCompanyId,
            UUID productCategoryId,
            String nameEn,
            String nameAr,
            ProductType productType,
            String baseUnit) {
        super(ikalCompanyId);
        this.productCategoryId = productCategoryId;
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.productType = Objects.requireNonNull(productType, "productType is required");
        this.baseUnit = requireText(baseUnit, "baseUnit is required").toUpperCase(Locale.ROOT);
        this.status = ProductStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void updateDescription(String descriptionEn, String descriptionAr) {
        boolean hasEnglish = StringUtils.hasText(descriptionEn);
        boolean hasArabic = StringUtils.hasText(descriptionAr);
        if (hasEnglish != hasArabic) {
            throw new IllegalArgumentException(
                    "descriptionEn and descriptionAr must be provided together");
        }
        this.descriptionEn = hasEnglish ? descriptionEn.trim() : null;
        this.descriptionAr = hasArabic ? descriptionAr.trim() : null;
    }

    public void assignCategory(UUID productCategoryId) {
        this.productCategoryId = Objects.requireNonNull(productCategoryId, "productCategoryId is required");
    }

    public void clearCategory() {
        productCategoryId = null;
    }

    public void changeProductType(ProductType productType) {
        this.productType = Objects.requireNonNull(productType, "productType is required");
    }

    public void changeBaseUnit(String baseUnit) {
        this.baseUnit = requireText(baseUnit, "baseUnit is required").toUpperCase(Locale.ROOT);
    }

    public void activate() {
        changeStatus(ProductStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(ProductStatus.INACTIVE, reason);
    }

    public void changeStatus(ProductStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == ProductStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Product cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getProductCategoryId() {
        return productCategoryId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    public String getDescriptionAr() {
        return descriptionAr;
    }

    public ProductType getProductType() {
        return productType;
    }

    public String getBaseUnit() {
        return baseUnit;
    }

    public ProductStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
