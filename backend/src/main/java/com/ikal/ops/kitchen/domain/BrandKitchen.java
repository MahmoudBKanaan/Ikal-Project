package com.ikal.ops.kitchen.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/**
 * Brand-to-kitchen routing link (SKB v3 §18.6).
 *
 * <p>Supports routing multiple brands to one kitchen when needed.
 */
@Entity
@Table(
        name = "brand_kitchens",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_brand_kitchens_brand_kitchen",
                columnNames = {"brand_id", "kitchen_id"}))
public class BrandKitchen extends BaseEntity {

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Column(name = "kitchen_id", nullable = false, updatable = false)
    private UUID kitchenId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BrandKitchenStatus status;

    @Column(name = "priority", nullable = false)
    private int priority;

    protected BrandKitchen() {
    }

    public BrandKitchen(UUID brandId, UUID kitchenId) {
        this(brandId, kitchenId, 0);
    }

    public BrandKitchen(UUID brandId, UUID kitchenId, int priority) {
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.kitchenId = Objects.requireNonNull(kitchenId, "kitchenId is required");
        this.status = BrandKitchenStatus.ACTIVE;
        changePriority(priority);
    }

    public void activate() {
        changeStatus(BrandKitchenStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(BrandKitchenStatus.INACTIVE, reason);
    }

    public void changeStatus(BrandKitchenStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == BrandKitchenStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        this.status = target;
    }

    public boolean linksBrand(UUID brandId) {
        return this.brandId != null && this.brandId.equals(brandId);
    }

    public boolean linksKitchen(UUID kitchenId) {
        return this.kitchenId != null && this.kitchenId.equals(kitchenId);
    }

    public UUID getBrandId() {
        return brandId;
    }

    public UUID getKitchenId() {
        return kitchenId;
    }

    public BrandKitchenStatus getStatus() {
        return status;
    }

    public int getPriority() { return priority; }

    public void changePriority(int priority) {
        if (priority < 0) throw new IllegalArgumentException("priority must be non-negative");
        this.priority = priority;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
