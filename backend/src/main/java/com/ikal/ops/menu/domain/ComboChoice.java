package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.money.MoneyValues;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Ordered component menu item selectable within a combo group. */
@Entity
@Table(name = "combo_choices")
public class ComboChoice extends BaseEntity {

    @Column(name = "combo_group_id", nullable = false, updatable = false)
    private UUID comboGroupId;

    @Column(name = "component_menu_item_id", nullable = false, updatable = false)
    private UUID componentMenuItemId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "price_delta", nullable = false, precision = 19, scale = 4)
    private BigDecimal priceDelta;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "default_choice", nullable = false)
    private boolean defaultChoice;

    protected ComboChoice() {
    }

    public ComboChoice(UUID comboGroupId, UUID componentMenuItemId, Integer quantity,
            BigDecimal priceDelta, Integer sortOrder, boolean defaultChoice) {
        this.comboGroupId = Objects.requireNonNull(comboGroupId, "comboGroupId is required");
        this.componentMenuItemId = Objects.requireNonNull(
                componentMenuItemId, "componentMenuItemId is required");
        this.quantity = requirePositive(quantity);
        this.priceDelta = MoneyValues.requireSigned(priceDelta);
        this.sortOrder = requireNonNegative(sortOrder);
        this.defaultChoice = defaultChoice;
    }

    public UUID getComboGroupId() {
        return comboGroupId;
    }

    public UUID getComponentMenuItemId() {
        return componentMenuItemId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getPriceDelta() {
        return priceDelta;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public boolean isDefaultChoice() {
        return defaultChoice;
    }

    private static Integer requirePositive(Integer value) {
        Objects.requireNonNull(value, "quantity is required");
        if (value < 1) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        return value;
    }

    private static Integer requireNonNegative(Integer value) {
        Objects.requireNonNull(value, "sortOrder is required");
        if (value < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        return value;
    }
}
