package com.ikal.ops.product.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Sellable or stock-tracked SKU variant belonging to one Product (SKB v3 §19.3). */
@Entity
@Table(
        name = "product_variants",
        uniqueConstraints = @UniqueConstraint(name = "uq_product_variants_sku", columnNames = "sku"))
public class ProductVariant extends BaseEntity {

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "sku", nullable = false, length = 100, unique = true)
    private String sku;

    @Column(name = "barcode", length = 64)
    private String barcode;

    @Column(name = "unit", length = 50)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ProductVariantStatus status;

    protected ProductVariant() {
    }

    public ProductVariant(UUID productId, String nameEn, String nameAr, String sku) {
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.sku = normalizeSku(sku);
        status = ProductVariantStatus.ACTIVE;
    }

    public void updateIdentity(String barcode, String unit) {
        this.barcode = optionalText(barcode);
        String normalizedUnit = optionalText(unit);
        if (normalizedUnit != null) {
            this.unit = normalizedUnit.toUpperCase(Locale.ROOT);
        }
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changeSku(String sku) {
        this.sku = normalizeSku(sku);
    }

    public void activate() {
        changeStatus(ProductVariantStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(ProductVariantStatus.INACTIVE, reason);
    }

    public void changeStatus(ProductVariantStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == ProductVariantStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Product variant cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getProductId() {
        return productId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getSku() {
        return sku;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getUnit() {
        return unit;
    }

    public ProductVariantStatus getStatus() {
        return status;
    }

    private static String normalizeSku(String value) {
        String sku = requireText(value, "sku is required").toUpperCase(Locale.ROOT);
        if (!sku.matches("[A-Z0-9][A-Z0-9._-]*")) {
            throw new IllegalArgumentException("sku format is invalid");
        }
        return sku;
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
