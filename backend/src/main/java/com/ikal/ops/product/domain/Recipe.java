package com.ikal.ops.product.domain;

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
@Table(name = "recipes")
public class Recipe extends BaseEntity {

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "product_variant_id", nullable = false, updatable = false)
    private UUID productVariantId;

    @Column(name = "yield_quantity", nullable = false, precision = 18, scale = 6)
    private BigDecimal yieldQuantity;

    @Column(name = "yield_unit", nullable = false, length = 50)
    private String yieldUnit;

    @Column(name = "recipe_version", nullable = false)
    private int recipeVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private RecipeStatus status;

    protected Recipe() {
    }

    public Recipe(
            UUID productId,
            UUID productVariantId,
            BigDecimal yieldQuantity,
            String yieldUnit,
            int recipeVersion) {
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.productVariantId = Objects.requireNonNull(productVariantId, "productVariantId is required");
        this.yieldQuantity = requirePositive(yieldQuantity);
        this.yieldUnit = requireText(yieldUnit, "yieldUnit is required").toUpperCase(java.util.Locale.ROOT);
        if (recipeVersion < 1) {
            throw new IllegalArgumentException("recipeVersion must be >= 1");
        }
        this.recipeVersion = recipeVersion;
        this.status = RecipeStatus.ACTIVE;
    }

    public UUID getProductId() {
        return productId;
    }

    public UUID getProductVariantId() {
        return productVariantId;
    }

    public BigDecimal getYieldQuantity() {
        return yieldQuantity;
    }

    public String getYieldUnit() {
        return yieldUnit;
    }

    public int getRecipeVersion() {
        return recipeVersion;
    }

    public RecipeStatus getStatus() {
        return status;
    }

    private static BigDecimal requirePositive(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("yieldQuantity must be positive");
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
