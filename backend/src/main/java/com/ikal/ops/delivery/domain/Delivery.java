package com.ikal.ops.delivery.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "deliveries")
public class Delivery extends IkalScopedEntity {
    @Column(name = "order_id", nullable = false, updatable = false) private UUID orderId;
    @Column(name = "outlet_id", nullable = false, updatable = false) private UUID outletId;
    @Column(name = "zone_id") private UUID zoneId;
    @Column(name = "courier_id") private UUID courierId;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30) private DeliveryStatus status;
    @Column(name = "estimated_delivery_at") private Instant estimatedDeliveryAt;
    @Column(name = "picked_up_at") private Instant pickedUpAt;
    @Column(name = "out_for_delivery_at") private Instant outForDeliveryAt;
    @Column(name = "delivered_at") private Instant deliveredAt;
    @Column(name = "failed_at") private Instant failedAt;
    @Column(name = "failure_reason", length = 500) private String failureReason;
    @Column(name = "latest_latitude", precision = 9, scale = 6) private BigDecimal latestLatitude;
    @Column(name = "latest_longitude", precision = 9, scale = 6) private BigDecimal latestLongitude;
    @Column(name = "latest_location_at") private Instant latestLocationAt;

    protected Delivery() {}
    public Delivery(UUID companyId, UUID orderId, UUID outletId, UUID zoneId, Instant estimatedDeliveryAt) {
        super(companyId);
        this.orderId = Objects.requireNonNull(orderId, "orderId is required");
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.zoneId = zoneId;
        this.estimatedDeliveryAt = estimatedDeliveryAt;
        this.status = DeliveryStatus.UNASSIGNED;
    }
    public DeliveryStatus assign(UUID courierId) {
        if (status != DeliveryStatus.UNASSIGNED
                && status != DeliveryStatus.ASSIGNED
                && status != DeliveryStatus.PICKED_UP
                && status != DeliveryStatus.OUT_FOR_DELIVERY) throw invalid("assign");
        DeliveryStatus previous = status;
        this.courierId = Objects.requireNonNull(courierId, "courierId is required");
        if (status == DeliveryStatus.UNASSIGNED) status = DeliveryStatus.ASSIGNED;
        return previous;
    }
    public DeliveryStatus markPickedUp(Instant now) {
        require(DeliveryStatus.ASSIGNED); DeliveryStatus previous = status;
        pickedUpAt = Objects.requireNonNull(now); status = DeliveryStatus.PICKED_UP; return previous;
    }
    public DeliveryStatus markOutForDelivery(Instant now) {
        require(DeliveryStatus.PICKED_UP); DeliveryStatus previous = status;
        outForDeliveryAt = Objects.requireNonNull(now); status = DeliveryStatus.OUT_FOR_DELIVERY; return previous;
    }
    public DeliveryStatus markDelivered(Instant now) {
        require(DeliveryStatus.OUT_FOR_DELIVERY); DeliveryStatus previous = status;
        deliveredAt = Objects.requireNonNull(now); status = DeliveryStatus.DELIVERED; return previous;
    }
    public DeliveryStatus markFailed(Instant now, String reason) {
        if (status == DeliveryStatus.DELIVERED || status == DeliveryStatus.FAILED) throw invalid("fail");
        DeliveryStatus previous = status; failedAt = Objects.requireNonNull(now);
        if (!StringUtils.hasText(reason)) throw new IllegalArgumentException("failure reason is required");
        failureReason = reason.trim(); status = DeliveryStatus.FAILED; return previous;
    }
    public void updateLocation(BigDecimal latitude, BigDecimal longitude, Instant recordedAt) {
        if (status != DeliveryStatus.PICKED_UP && status != DeliveryStatus.OUT_FOR_DELIVERY) throw invalid("update location");
        if (courierId == null) throw new IllegalStateException("delivery has no courier");
        coordinate(latitude, -90, 90, "latitude"); coordinate(longitude, -180, 180, "longitude");
        Objects.requireNonNull(recordedAt, "recordedAt is required");
        if (latestLocationAt != null && recordedAt.isBefore(latestLocationAt)) throw new IllegalStateException("location update is older than current location");
        latestLatitude = latitude; latestLongitude = longitude; latestLocationAt = recordedAt;
    }
    private void require(DeliveryStatus expected) { if (status != expected) throw invalid("transition"); }
    private IllegalStateException invalid(String action) { return new IllegalStateException("cannot " + action + " delivery from " + status); }
    private static void coordinate(BigDecimal value, int min, int max, String name) {
        Objects.requireNonNull(value, name + " is required");
        if (value.compareTo(BigDecimal.valueOf(min)) < 0 || value.compareTo(BigDecimal.valueOf(max)) > 0) throw new IllegalArgumentException(name + " is outside its valid range");
    }
    public UUID getOrderId() { return orderId; }
    public UUID getOutletId() { return outletId; }
    public UUID getZoneId() { return zoneId; }
    public UUID getCourierId() { return courierId; }
    public DeliveryStatus getStatus() { return status; }
    public Instant getEstimatedDeliveryAt() { return estimatedDeliveryAt; }
    public Instant getPickedUpAt() { return pickedUpAt; }
    public Instant getOutForDeliveryAt() { return outForDeliveryAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Instant getFailedAt() { return failedAt; }
    public String getFailureReason() { return failureReason; }
    public BigDecimal getLatestLatitude() { return latestLatitude; }
    public BigDecimal getLatestLongitude() { return latestLongitude; }
    public Instant getLatestLocationAt() { return latestLocationAt; }
}
