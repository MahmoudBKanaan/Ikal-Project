package com.ikal.ops.order.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Append-only record of one valid order status transition. */
@Entity
@Immutable
@Table(name = "order_status_history")
public class OrderStatusHistory extends BaseEntity {
    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", nullable = false, updatable = false, length = 40)
    private OrderStatus fromStatus;
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, updatable = false, length = 40)
    private OrderStatus toStatus;
    @Column(name = "changed_by", updatable = false)
    private UUID changedBy;
    @Column(name = "reason", updatable = false, length = 1000)
    private String reason;
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    protected OrderStatusHistory() { }

    public OrderStatusHistory(UUID orderId, OrderStatus fromStatus, OrderStatus toStatus,
            UUID changedBy, String reason, Instant changedAt) {
        this.orderId=Objects.requireNonNull(orderId,"orderId is required");
        this.fromStatus=Objects.requireNonNull(fromStatus,"fromStatus is required");
        this.toStatus=Objects.requireNonNull(toStatus,"toStatus is required");
        if(fromStatus==toStatus) throw new IllegalArgumentException("status transition must change status");
        this.changedBy=changedBy;
        this.reason=requireReason(reason);
        this.changedAt=Objects.requireNonNull(changedAt,"changedAt is required");
    }

    @Override public void markUpdated(UUID userId) { throw appendOnly(); }
    @Override public void markDeleted(UUID userId) { throw appendOnly(); }
    @Override public void restore(UUID userId) { throw appendOnly(); }

    public UUID getOrderId(){return orderId;}
    public OrderStatus getFromStatus(){return fromStatus;}
    public OrderStatus getToStatus(){return toStatus;}
    public UUID getChangedBy(){return changedBy;}
    public String getReason(){return reason;}
    public Instant getChangedAt(){return changedAt;}

    private static UnsupportedOperationException appendOnly(){
        return new UnsupportedOperationException("order status history is append-only");
    }
    private static String requireReason(String value){
        if(value==null||value.isBlank()) return null;
        String normalized=value.trim();
        if(normalized.codePointCount(0,normalized.length())>1000
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)){
            throw new IllegalArgumentException("reason is invalid");
        }
        return normalized;
    }
}
