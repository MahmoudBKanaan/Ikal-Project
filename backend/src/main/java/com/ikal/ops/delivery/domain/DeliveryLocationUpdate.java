package com.ikal.ops.delivery.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "delivery_location_updates")
public class DeliveryLocationUpdate {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "delivery_id", nullable = false, updatable = false) private UUID deliveryId;
    @Column(name = "courier_id", nullable = false, updatable = false) private UUID courierId;
    @Column(name = "latitude", nullable = false, updatable = false, precision = 9, scale = 6) private BigDecimal latitude;
    @Column(name = "longitude", nullable = false, updatable = false, precision = 9, scale = 6) private BigDecimal longitude;
    @Column(name = "recorded_at", nullable = false, updatable = false) private Instant recordedAt;
    @Column(name = "received_at", nullable = false, updatable = false) private Instant receivedAt;
    @Column(name = "actor_user_id", updatable = false) private UUID actorUserId;
    protected DeliveryLocationUpdate() {}
    public DeliveryLocationUpdate(UUID deliveryId, UUID courierId, BigDecimal latitude,
            BigDecimal longitude, Instant recordedAt, Instant receivedAt, UUID actorUserId) {
        this.deliveryId = Objects.requireNonNull(deliveryId); this.courierId = Objects.requireNonNull(courierId);
        this.latitude = Objects.requireNonNull(latitude); this.longitude = Objects.requireNonNull(longitude);
        this.recordedAt = Objects.requireNonNull(recordedAt); this.receivedAt = Objects.requireNonNull(receivedAt);
        this.actorUserId = actorUserId;
    }
}
