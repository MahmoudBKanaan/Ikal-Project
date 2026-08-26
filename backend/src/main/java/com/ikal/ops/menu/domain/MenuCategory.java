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

/** Ordered bilingual category within one Menu (SKB v3 §19.5). */
@Entity
@Table(name = "menu_categories")
public class MenuCategory extends BaseEntity {

    @Column(name = "menu_id", nullable = false, updatable = false)
    private UUID menuId;

    @Column(name = "parent_category_id")
    private UUID parentCategoryId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "icon_file_id", length = 255)
    private String iconFileId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private MenuCategoryStatus status;

    protected MenuCategory() {
    }

    public MenuCategory(
            UUID menuId,
            UUID parentCategoryId,
            String nameEn,
            String nameAr,
            Integer sortOrder) {
        this(menuId, parentCategoryId, nameEn, nameAr, sortOrder, null);
    }

    public MenuCategory(
            UUID menuId,
            UUID parentCategoryId,
            String nameEn,
            String nameAr,
            Integer sortOrder,
            String iconFileId) {
        this.menuId = Objects.requireNonNull(menuId, "menuId is required");
        this.parentCategoryId = parentCategoryId;
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.sortOrder = requireSortOrder(sortOrder);
        this.iconFileId = optionalText(iconFileId);
        status = MenuCategoryStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void moveUnder(UUID parentCategoryId) {
        if (parentCategoryId != null && parentCategoryId.equals(getId())) {
            throw new IllegalArgumentException("category cannot be its own parent");
        }
        this.parentCategoryId = parentCategoryId;
    }

    public void changeSortOrder(Integer sortOrder) {
        this.sortOrder = requireSortOrder(sortOrder);
    }

    public void changeIcon(String iconFileId) {
        this.iconFileId = optionalText(iconFileId);
    }

    public void activate() {
        changeStatus(MenuCategoryStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(MenuCategoryStatus.INACTIVE, reason);
    }

    public void changeStatus(MenuCategoryStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == MenuCategoryStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Menu category cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getMenuId() {
        return menuId;
    }

    public UUID getParentCategoryId() {
        return parentCategoryId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public String getIconFileId() {
        return iconFileId;
    }

    public MenuCategoryStatus getStatus() {
        return status;
    }

    private static Integer requireSortOrder(Integer value) {
        if (value == null) {
            throw new NullPointerException("sortOrder is required");
        }
        if (value < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        return value;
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
