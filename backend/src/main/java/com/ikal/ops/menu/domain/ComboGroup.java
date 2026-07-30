package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Bilingual selection slot belonging to a combo menu item. */
@Entity
@Table(name = "combo_groups")
public class ComboGroup extends BaseEntity {

    @Column(name = "menu_item_id", nullable = false, updatable = false)
    private UUID menuItemId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "required", nullable = false)
    private boolean required;

    @Column(name = "min_selections", nullable = false)
    private Integer minSelections;

    @Column(name = "max_selections", nullable = false)
    private Integer maxSelections;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    protected ComboGroup() {
    }

    public ComboGroup(UUID menuItemId, String nameEn, String nameAr, boolean required,
            Integer minSelections, Integer maxSelections, Integer sortOrder) {
        this.menuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        updateSelectionRules(required, minSelections, maxSelections);
        this.sortOrder = requireNonNegative(sortOrder, "sortOrder");
    }

    public void updateSelectionRules(boolean required, Integer minSelections, Integer maxSelections) {
        int minimum = requireNonNegative(minSelections, "minSelections");
        int maximum = requireNonNegative(maxSelections, "maxSelections");
        if (maximum < minimum) {
            throw new IllegalArgumentException("maxSelections must not be less than minSelections");
        }
        if (required && minimum < 1) {
            throw new IllegalArgumentException("required combo groups must select at least one choice");
        }
        this.required = required;
        this.minSelections = minimum;
        this.maxSelections = maximum;
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public boolean isRequired() {
        return required;
    }

    public Integer getMinSelections() {
        return minSelections;
    }

    public Integer getMaxSelections() {
        return maxSelections;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    private static int requireNonNegative(Integer value, String field) {
        Objects.requireNonNull(value, field + " is required");
        if (value < 0) {
            throw new IllegalArgumentException(field + " must be non-negative");
        }
        return value;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
