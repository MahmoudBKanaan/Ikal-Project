package com.ikal.ops.inventory.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "stock_counts")
public class StockCount extends IkalScopedEntity {
    @Column(name = "storage_location_id", nullable = false, updatable = false) private UUID locationId;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20) private StockCountStatus status;
    @Column(name = "started_by", nullable = false, updatable = false) private UUID startedBy;
    @Column(name = "started_at", nullable = false, updatable = false) private Instant startedAt;
    @Column(name = "completed_by") private UUID completedBy;
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "variance_total", nullable = false, precision = 19, scale = 4) private BigDecimal varianceTotal;

    protected StockCount() {}

    public StockCount(UUID companyId, UUID locationId, UUID actor, Instant at) {
        super(companyId);
        this.locationId = Objects.requireNonNull(locationId);
        this.startedBy = Objects.requireNonNull(actor);
        this.startedAt = Objects.requireNonNull(at);
        this.status = StockCountStatus.OPEN;
        this.varianceTotal = BigDecimal.ZERO.setScale(4);
    }

    public void complete(UUID actor, Instant at, BigDecimal totalVariance) {
        if (status != StockCountStatus.OPEN) throw new IllegalStateException("only an open stock count can be completed");
        this.completedBy = Objects.requireNonNull(actor);
        this.completedAt = Objects.requireNonNull(at);
        this.varianceTotal = Objects.requireNonNull(totalVariance).setScale(4);
        this.status = StockCountStatus.COMPLETED;
    }

    public UUID getLocationId() { return locationId; }
    public StockCountStatus getStatus() { return status; }
    public UUID getStartedBy() { return startedBy; }
    public Instant getStartedAt() { return startedAt; }
    public UUID getCompletedBy() { return completedBy; }
    public Instant getCompletedAt() { return completedAt; }
    public BigDecimal getVarianceTotal() { return varianceTotal; }
}
