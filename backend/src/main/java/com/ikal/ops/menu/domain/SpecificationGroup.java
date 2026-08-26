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

@Entity
@Table(name = "specification_groups")
public class SpecificationGroup extends BaseEntity {

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "required", nullable = false)
    private boolean required;

    @Column(name = "min_selections", nullable = false)
    private int minSelections;

    @Column(name = "max_selections", nullable = false)
    private int maxSelections;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private SpecificationGroupStatus status;

    protected SpecificationGroup() {}

    public SpecificationGroup(
            UUID brandId,
            String nameEn,
            String nameAr,
            boolean required,
            int minSelections,
            int maxSelections) {
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.status = SpecificationGroupStatus.ACTIVE;
        rename(nameEn, nameAr);
        updateSelectionRules(required, minSelections, maxSelections);
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void updateSelectionRules(boolean required, int minSelections, int maxSelections) {
        if (minSelections < 0 || maxSelections < 0) {
            throw new IllegalArgumentException("selection bounds must be non-negative");
        }
        if (maxSelections < minSelections) {
            throw new IllegalArgumentException("maxSelections must be greater than or equal to minSelections");
        }
        if (required && minSelections < 1) {
            throw new IllegalArgumentException("required groups need a minimum of one selection");
        }
        this.required = required;
        this.minSelections = minSelections;
        this.maxSelections = maxSelections;
    }

    public void activate() {
        this.status = SpecificationGroupStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = SpecificationGroupStatus.INACTIVE;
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

    public int getMinSelections() {
        return minSelections;
    }

    public int getMaxSelections() {
        return maxSelections;
    }

    public SpecificationGroupStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
