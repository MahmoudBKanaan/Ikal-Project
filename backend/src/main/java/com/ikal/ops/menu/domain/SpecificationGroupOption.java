package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "specification_group_options")
public class SpecificationGroupOption extends BaseEntity {

    @Column(name = "specification_group_id", nullable = false, updatable = false)
    private UUID specificationGroupId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "price_delta", nullable = false, precision = 19, scale = 4)
    private BigDecimal priceDelta;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "default_option", nullable = false)
    private boolean defaultOption;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private SpecificationGroupStatus status;

    protected SpecificationGroupOption() {}

    public SpecificationGroupOption(
            UUID specificationGroupId,
            String nameEn,
            String nameAr,
            BigDecimal priceDelta,
            int sortOrder,
            boolean defaultOption) {
        this.specificationGroupId = Objects.requireNonNull(specificationGroupId, "specificationGroupId is required");
        this.status = SpecificationGroupStatus.ACTIVE;
        rename(nameEn, nameAr);
        changePriceDelta(priceDelta);
        changeSortOrder(sortOrder);
        this.defaultOption = defaultOption;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changePriceDelta(BigDecimal priceDelta) {
        this.priceDelta = Objects.requireNonNull(priceDelta, "priceDelta is required");
    }

    public void changeSortOrder(int sortOrder) {
        if (sortOrder < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        this.sortOrder = sortOrder;
    }

    public void markDefault() {
        this.defaultOption = true;
    }

    public void clearDefault() {
        this.defaultOption = false;
    }

    public void activate() {
        this.status = SpecificationGroupStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = SpecificationGroupStatus.INACTIVE;
    }

    public UUID getSpecificationGroupId() {
        return specificationGroupId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public BigDecimal getPriceDelta() {
        return priceDelta;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isDefaultOption() {
        return defaultOption;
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
