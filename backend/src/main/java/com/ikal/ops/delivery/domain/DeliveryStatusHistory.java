package com.ikal.ops.delivery.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "delivery_status_history")
public class DeliveryStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "delivery_id", nullable = false, updatable = false) private UUID deliveryId;
    @Enumerated(EnumType.STRING) @Column(name = "from_status", updatable = false) private DeliveryStatus fromStatus;
    @Enumerated(EnumType.STRING) @Column(name = "to_status", nullable = false, updatable = false) private DeliveryStatus toStatus;
    @Column(name = "actor_user_id", updatable = false) private UUID actorUserId;
    @Column(name = "reason", updatable = false, length = 500) private String reason;
    @Column(name = "latitude", updatable = false, precision = 9, scale = 6) private BigDecimal latitude;
    @Column(name = "longitude", updatable = false, precision = 9, scale = 6) private BigDecimal longitude;
    @Column(name = "changed_at", nullable = false, updatable = false) private Instant changedAt;
    protected DeliveryStatusHistory() {}
    public DeliveryStatusHistory(UUID deliveryId, DeliveryStatus fromStatus, DeliveryStatus toStatus,
            UUID actorUserId, String reason, BigDecimal latitude, BigDecimal longitude, Instant changedAt) {
        this.deliveryId = Objects.requireNonNull(deliveryId); this.fromStatus = fromStatus;
        this.toStatus = Objects.requireNonNull(toStatus); this.actorUserId = actorUserId;
        this.reason = reason; this.latitude = latitude; this.longitude = longitude;
        this.changedAt = Objects.requireNonNull(changedAt);
    }
    public UUID getId() { return id; }
    public DeliveryStatus getFromStatus() { return fromStatus; }
    public DeliveryStatus getToStatus() { return toStatus; }
    public UUID getActorUserId() { return actorUserId; }
    public String getReason() { return reason; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public Instant getChangedAt() { return changedAt; }
}
