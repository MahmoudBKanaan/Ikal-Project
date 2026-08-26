package com.ikal.ops.kitchen.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/**
 * Kitchen operating unit (SKB v3 §18.5).
 *
 * <p>Lives under {@code com.ikal.ops.kitchen}, not {@code organization}.
 */
@Entity
@Table(name = "kitchens")
public class Kitchen extends IkalScopedEntity {

    @Column(name = "outlet_id", nullable = false, updatable = false)
    private UUID outletId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "routing_key", nullable = false, length = 50)
    private String routingKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "kitchen_type", nullable = false, length = 50)
    private KitchenType kitchenType;

    @Column(name = "capacity_level")
    private Integer capacityLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private KitchenStatus status;

    protected Kitchen() {
    }

    public Kitchen(
            UUID ikalCompanyId,
            UUID outletId,
            String nameEn,
            String nameAr,
            String routingKey,
            KitchenType kitchenType) {
        super(ikalCompanyId);
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.routingKey = normalizeRoutingKey(routingKey);
        this.kitchenType = Objects.requireNonNull(kitchenType, "kitchenType is required");
        this.status = KitchenStatus.ACTIVE;
    }

    public Kitchen(UUID ikalCompanyId, UUID outletId, String nameEn, String nameAr,
            KitchenType kitchenType) {
        this(ikalCompanyId, outletId, nameEn, nameAr, "GENERAL", kitchenType);
    }

    public void activate() {
        changeStatus(KitchenStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(KitchenStatus.INACTIVE, reason);
    }

    public void changeStatus(KitchenStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == KitchenStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Kitchen cannot transition from " + status + " to " + target);
        }
        this.status = target;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changeKitchenType(KitchenType kitchenType) {
        this.kitchenType = Objects.requireNonNull(kitchenType, "kitchenType is required");
    }

    public void changeRoutingKey(String routingKey) {
        this.routingKey = normalizeRoutingKey(routingKey);
    }

    public void changeCapacityLevel(Integer capacityLevel) {
        if (capacityLevel != null && capacityLevel < 0) {
            throw new IllegalArgumentException("capacityLevel must be non-negative");
        }
        this.capacityLevel = capacityLevel;
    }

    public boolean belongsToOutlet(UUID outletId) {
        return this.outletId != null && this.outletId.equals(outletId);
    }

    public UUID getOutletId() {
        return outletId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getRoutingKey() { return routingKey; }

    public KitchenType getKitchenType() {
        return kitchenType;
    }

    public Integer getCapacityLevel() {
        return capacityLevel;
    }

    public KitchenStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }


    public static String normalizeRoutingKey(String value) {
        String key = requireText(value, "routingKey is required").toUpperCase(java.util.Locale.ROOT);
        if (!key.matches("[A-Z0-9][A-Z0-9_]{0,49}")) {
            throw new IllegalArgumentException("routingKey must contain only A-Z, 0-9 and underscore");
        }
        return key;
    }
}
