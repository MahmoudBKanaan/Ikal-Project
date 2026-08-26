package com.ikal.ops.product.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "recipe_lines")
public class RecipeLine extends BaseEntity {

    @Column(name = "recipe_id", nullable = false, updatable = false)
    private UUID recipeId;

    @Column(name = "inventory_item_id", nullable = false, updatable = false)
    private UUID inventoryItemId;

    @Column(name = "quantity", nullable = false, precision = 18, scale = 6)
    private BigDecimal quantity;

    @Column(name = "unit", nullable = false, length = 50)
    private String unit;

    protected RecipeLine() {
    }

    public RecipeLine(UUID recipeId, UUID inventoryItemId, BigDecimal quantity, String unit) {
        this.recipeId = Objects.requireNonNull(recipeId, "recipeId is required");
        this.inventoryItemId = Objects.requireNonNull(inventoryItemId, "inventoryItemId is required");
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.quantity = quantity;
        this.unit = requireText(unit, "unit is required").toUpperCase(Locale.ROOT);
    }

    public UUID getRecipeId() {
        return recipeId;
    }

    public UUID getInventoryItemId() {
        return inventoryItemId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
