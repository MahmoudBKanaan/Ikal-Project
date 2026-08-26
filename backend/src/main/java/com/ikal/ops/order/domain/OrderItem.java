package com.ikal.ops.order.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Immutable item identity/name/price snapshot captured when an order is created. */
@Entity
@Table(name = "order_items")
public class OrderItem extends BaseEntity {
    @Column(name = "order_id", nullable = false, updatable = false) private UUID orderId;
    @Column(name = "menu_item_id", nullable = false, updatable = false) private UUID menuItemId;
    @Column(name = "kitchen_id", nullable = false, updatable = false) private UUID kitchenId;
    @Column(name = "product_id", updatable = false) private UUID productId;
    @Column(name = "item_name_snapshot_en", nullable = false, updatable = false, length = 255)
    private String itemNameSnapshotEn;
    @Column(name = "item_name_snapshot_ar", nullable = false, updatable = false, length = 255)
    private String itemNameSnapshotAr;
    @Column(name = "quantity", nullable = false, updatable = false) private Integer quantity;
    @Column(name = "unit_price", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;
    @Column(name = "total_price", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal totalPrice;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30) private OrderItemStatus status;

    protected OrderItem() { }

    public OrderItem(UUID orderId, UUID menuItemId, UUID kitchenId, UUID productId, String itemNameSnapshotEn,
            String itemNameSnapshotAr, int quantity, BigDecimal unitPrice) {
        this.orderId = Objects.requireNonNull(orderId, "orderId is required");
        this.menuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        this.kitchenId = Objects.requireNonNull(kitchenId, "kitchenId is required");
        this.productId = productId;
        this.itemNameSnapshotEn = requireName(itemNameSnapshotEn, "itemNameSnapshotEn");
        this.itemNameSnapshotAr = requireName(itemNameSnapshotAr, "itemNameSnapshotAr");
        if (quantity < 1 || quantity > 999) throw new IllegalArgumentException("quantity is invalid");
        this.quantity = quantity;
        this.unitPrice = requireMoney(unitPrice, "unitPrice");
        this.totalPrice = requireMoney(unitPrice.multiply(BigDecimal.valueOf(quantity)), "totalPrice");
        this.status = OrderItemStatus.PENDING;
    }

    public OrderItem(UUID orderId, UUID menuItemId, UUID productId, String itemNameSnapshotEn,
            String itemNameSnapshotAr, int quantity, BigDecimal unitPrice) {
        this(orderId, menuItemId, new UUID(0L, 0L), productId, itemNameSnapshotEn,
                itemNameSnapshotAr, quantity, unitPrice);
    }

    public void confirm() { transition(OrderItemStatus.PENDING, OrderItemStatus.CONFIRMED); }
    public void markPreparing() { transition(OrderItemStatus.CONFIRMED, OrderItemStatus.PREPARING); }
    public void markReady() { transition(OrderItemStatus.PREPARING, OrderItemStatus.READY); }
    public void complete() { transition(OrderItemStatus.READY, OrderItemStatus.COMPLETED); }
    public void cancel() {
        if (status != OrderItemStatus.PENDING && status != OrderItemStatus.CONFIRMED) {
            throw new IllegalStateException("order item cannot cancel from " + status);
        }
        status = OrderItemStatus.CANCELLED;
    }

    public UUID getOrderId() { return orderId; }
    public UUID getMenuItemId() { return menuItemId; }
    public UUID getKitchenId() { return kitchenId; }
    public UUID getProductId() { return productId; }
    public String getItemNameSnapshotEn() { return itemNameSnapshotEn; }
    public String getItemNameSnapshotAr() { return itemNameSnapshotAr; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public OrderItemStatus getStatus() { return status; }

    private void transition(OrderItemStatus from, OrderItemStatus to) {
        if (status != from) throw new IllegalStateException("order item must be " + from + " but was " + status);
        status = to;
    }
    private static String requireName(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        String normalized=value.trim();
        if (normalized.codePointCount(0,normalized.length())>255
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
    private static BigDecimal requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum()<0 || value.scale()>4 || value.precision()>19) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value;
    }
}
