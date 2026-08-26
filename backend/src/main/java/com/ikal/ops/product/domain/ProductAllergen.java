package com.ikal.ops.product.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "product_allergens")
public class ProductAllergen extends BaseEntity {

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "product_variant_id")
    private UUID productVariantId;

    @Column(name = "allergen_id", nullable = false, updatable = false)
    private UUID allergenId;

    @Enumerated(EnumType.STRING)
    @Column(name = "presence_type", nullable = false, length = 30)
    private AllergenPresenceType presenceType;

    protected ProductAllergen() {
    }

    public ProductAllergen(
            UUID productId, UUID productVariantId, UUID allergenId, AllergenPresenceType presenceType) {
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.productVariantId = productVariantId;
        this.allergenId = Objects.requireNonNull(allergenId, "allergenId is required");
        this.presenceType = Objects.requireNonNull(presenceType, "presenceType is required");
    }

    public UUID getProductId() {
        return productId;
    }

    public UUID getProductVariantId() {
        return productVariantId;
    }

    public UUID getAllergenId() {
        return allergenId;
    }

    public AllergenPresenceType getPresenceType() {
        return presenceType;
    }
}
