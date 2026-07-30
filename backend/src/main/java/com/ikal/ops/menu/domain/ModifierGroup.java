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

/** Brand-owned bilingual selection group for menu-item modifiers (SKB v3 section 19.8). */
@Entity
@Table(name = "modifier_groups")
public class ModifierGroup extends BaseEntity {

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ModifierGroupStatus status;

    protected ModifierGroup() {
    }

    public ModifierGroup(
            UUID brandId,
            String nameEn,
            String nameAr,
            boolean required,
            Integer minSelections,
            Integer maxSelections) {
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        updateSelectionRules(required, minSelections, maxSelections);
        status = ModifierGroupStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void updateSelectionRules(
            boolean required, Integer minSelections, Integer maxSelections) {
        int minimum = requireNonNegative(minSelections, "minSelections");
        int maximum = requireNonNegative(maxSelections, "maxSelections");
        if (maximum < minimum) {
            throw new IllegalArgumentException("maxSelections must not be less than minSelections");
        }
        if (required && minimum < 1) {
            throw new IllegalArgumentException("required modifier groups must select at least one option");
        }
        this.required = required;
        this.minSelections = minimum;
        this.maxSelections = maximum;
    }

    public void activate() {
        changeStatus(ModifierGroupStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(ModifierGroupStatus.INACTIVE, reason);
    }

    public void changeStatus(ModifierGroupStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == ModifierGroupStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Modifier group cannot transition from " + status + " to " + target);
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

    public boolean isRequired() {
        return required;
    }

    public Integer getMinSelections() {
        return minSelections;
    }

    public Integer getMaxSelections() {
        return maxSelections;
    }

    public ModifierGroupStatus getStatus() {
        return status;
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
