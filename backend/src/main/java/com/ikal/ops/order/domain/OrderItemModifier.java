package com.ikal.ops.order.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Immutable modifier identity, bilingual name, and price snapshot for an ordered item. */
@Entity
@Table(name = "order_item_modifiers")
public class OrderItemModifier extends BaseEntity {
    @Column(name = "order_item_id", nullable = false, updatable = false)
    private UUID orderItemId;

    @Column(name = "modifier_id", nullable = false, updatable = false)
    private UUID modifierId;

    @Column(name = "modifier_name_snapshot_en", nullable = false, updatable = false, length = 255)
    private String modifierNameSnapshotEn;

    @Column(name = "modifier_name_snapshot_ar", nullable = false, updatable = false, length = 255)
    private String modifierNameSnapshotAr;

    @Column(name = "price_delta_snapshot", nullable = false, updatable = false,
            precision = 19, scale = 4)
    private BigDecimal priceDeltaSnapshot;

    protected OrderItemModifier() { }

    public OrderItemModifier(UUID orderItemId, UUID modifierId, String modifierNameSnapshotEn,
            String modifierNameSnapshotAr, BigDecimal priceDeltaSnapshot) {
        this.orderItemId = Objects.requireNonNull(orderItemId, "orderItemId is required");
        this.modifierId = Objects.requireNonNull(modifierId, "modifierId is required");
        this.modifierNameSnapshotEn = requireName(modifierNameSnapshotEn,
                "modifierNameSnapshotEn");
        this.modifierNameSnapshotAr = requireName(modifierNameSnapshotAr,
                "modifierNameSnapshotAr");
        this.priceDeltaSnapshot = requireMoney(priceDeltaSnapshot);
    }

    public UUID getOrderItemId() { return orderItemId; }
    public UUID getModifierId() { return modifierId; }
    public String getModifierNameSnapshotEn() { return modifierNameSnapshotEn; }
    public String getModifierNameSnapshotAr() { return modifierNameSnapshotAr; }
    public BigDecimal getPriceDeltaSnapshot() { return priceDeltaSnapshot; }

    private static String requireName(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 255
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }

    private static BigDecimal requireMoney(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.scale() > 4 || value.precision() > 19) {
            throw new IllegalArgumentException("priceDeltaSnapshot is invalid");
        }
        return value;
    }
}
