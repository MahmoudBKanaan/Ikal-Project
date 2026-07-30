package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Bilingual Menu owned by one Brand (SKB v3 §19.4). */
@Entity
@Table(name = "menus")
public class Menu extends BaseEntity {

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private MenuStatus status;

    protected Menu() {
    }

    public Menu(UUID brandId, String nameEn, String nameAr) {
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        status = MenuStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void activate() {
        changeStatus(MenuStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(MenuStatus.INACTIVE, reason);
    }

    public void changeStatus(MenuStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == MenuStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Menu cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public MenuStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
