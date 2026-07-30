package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.money.MoneyValues;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Ordered selectable value for an item specification (SKB v3 section 19.12). */
@Entity
@Table(name = "item_specification_options")
public class ItemSpecificationOption extends BaseEntity {

    @Column(name = "specification_id", nullable = false, updatable = false)
    private UUID specificationId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "price_delta", nullable = false, precision = 19, scale = 4)
    private BigDecimal priceDelta;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "default_option", nullable = false)
    private boolean defaultOption;

    protected ItemSpecificationOption() {
    }

    public ItemSpecificationOption(
            UUID specificationId,
            String nameEn,
            String nameAr,
            BigDecimal priceDelta,
            Integer sortOrder,
            boolean defaultOption) {
        this.specificationId = Objects.requireNonNull(
                specificationId, "specificationId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.priceDelta = MoneyValues.requireSigned(priceDelta);
        this.sortOrder = requireSortOrder(sortOrder);
        this.defaultOption = defaultOption;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changePriceDelta(BigDecimal priceDelta) {
        this.priceDelta = MoneyValues.requireSigned(priceDelta);
    }

    public void changeSortOrder(Integer sortOrder) {
        this.sortOrder = requireSortOrder(sortOrder);
    }

    public void markDefault() {
        defaultOption = true;
    }

    public void clearDefault() {
        defaultOption = false;
    }

    public UUID getSpecificationId() {
        return specificationId;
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

    public Integer getSortOrder() {
        return sortOrder;
    }

    public boolean isDefaultOption() {
        return defaultOption;
    }

    private static Integer requireSortOrder(Integer value) {
        Objects.requireNonNull(value, "sortOrder is required");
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
}
