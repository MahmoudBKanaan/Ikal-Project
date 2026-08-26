package com.ikal.ops.product.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Reusable bilingual product classification owned by one Ikal company (SKB v3 §19.1). */
@Entity
@Table(name = "product_categories")
public class ProductCategory extends IkalScopedEntity {

    @Column(name = "parent_id")
    private UUID parentId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ProductCategoryStatus status;

    protected ProductCategory() {
    }

    public ProductCategory(UUID ikalCompanyId, String nameEn, String nameAr, UUID parentId) {
        super(ikalCompanyId);
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.parentId = parentId;
        this.status = ProductCategoryStatus.ACTIVE;
        rejectSelfParent();
    }

    public ProductCategory(UUID ikalCompanyId, String nameEn, String nameAr) {
        this(ikalCompanyId, nameEn, nameAr, null);
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void reparent(UUID parentId) {
        this.parentId = parentId;
        rejectSelfParent();
    }

    public void activate() {
        changeStatus(ProductCategoryStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(ProductCategoryStatus.INACTIVE, reason);
    }

    public void changeStatus(ProductCategoryStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == ProductCategoryStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Product category cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getParentId() {
        return parentId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public ProductCategoryStatus getStatus() {
        return status;
    }

    private void rejectSelfParent() {
        if (getId() != null && getId().equals(parentId)) {
            throw new IllegalArgumentException("product category cannot be its own parent");
        }
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
