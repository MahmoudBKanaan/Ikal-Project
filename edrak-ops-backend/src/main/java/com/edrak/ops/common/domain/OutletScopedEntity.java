package com.edrak.ops.common.domain;

import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

@MappedSuperclass
public abstract class OutletScopedEntity extends BrandScopedEntity {

    protected UUID outletId;

    public boolean belongsToOutlet(UUID outletId) {
        return this.outletId != null && this.outletId.equals(outletId);
    }
}

