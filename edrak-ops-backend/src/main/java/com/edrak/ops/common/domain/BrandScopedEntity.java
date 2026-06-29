package com.edrak.ops.common.domain;

import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

@MappedSuperclass
public abstract class BrandScopedEntity extends LegalEntityScopedEntity {

    protected UUID brandId;

    protected BrandScopedEntity() {
    }

    protected BrandScopedEntity(UUID edrakCompanyId, UUID legalEntityId, UUID brandId) {
        super(edrakCompanyId, legalEntityId);
        this.brandId = brandId;
    }

    public boolean belongsToBrand(UUID brandId) {
        return this.brandId != null && this.brandId.equals(brandId);
    }
}

