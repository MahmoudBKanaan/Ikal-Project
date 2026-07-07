package com.ikal.ops.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
public abstract class OutletScopedEntity extends BrandScopedEntity {

    @Column(name = "outlet_id", nullable = false, updatable = false)
    protected UUID outletId;

    protected OutletScopedEntity() {
    }

    protected OutletScopedEntity(UUID ikalCompanyId, UUID legalEntityId, UUID brandId, UUID outletId) {
        super(ikalCompanyId, legalEntityId, brandId);
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
    }

    public boolean belongsToOutlet(UUID outletId) {
        return this.outletId != null && this.outletId.equals(outletId);
    }

    public UUID getOutletId() {
        return outletId;
    }
}

