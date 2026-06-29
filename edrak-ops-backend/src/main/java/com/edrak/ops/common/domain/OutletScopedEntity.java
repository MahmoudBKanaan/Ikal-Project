package com.edrak.ops.common.domain;

import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

@MappedSuperclass
public abstract class OutletScopedEntity extends BrandScopedEntity {

    protected UUID outletId;

    protected OutletScopedEntity() {
    }

    protected OutletScopedEntity(UUID edrakCompanyId, UUID legalEntityId, UUID brandId, UUID outletId) {
        super(edrakCompanyId, legalEntityId, brandId);
        this.outletId = outletId;
    }

    public boolean belongsToOutlet(UUID outletId) {
        return this.outletId != null && this.outletId.equals(outletId);
    }
}

