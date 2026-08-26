package com.ikal.ops.delivery.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "delivery_carrier_zone_eligibility")
public class CarrierZoneEligibility {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID companyId;
    @Column(name = "carrier_id", nullable = false, updatable = false)
    private UUID carrierId;
    @Column(name = "zone_id", nullable = false, updatable = false)
    private UUID zoneId;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "created_by", updatable = false)
    private UUID createdBy;

    protected CarrierZoneEligibility() {}

    public CarrierZoneEligibility(UUID companyId, UUID carrierId, UUID zoneId, UUID actorId,
            Instant createdAt) {
        this.companyId = Objects.requireNonNull(companyId, "companyId is required");
        this.carrierId = Objects.requireNonNull(carrierId, "carrierId is required");
        this.zoneId = Objects.requireNonNull(zoneId, "zoneId is required");
        this.createdBy = actorId;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public UUID getCarrierId() { return carrierId; }
    public UUID getZoneId() { return zoneId; }
}
