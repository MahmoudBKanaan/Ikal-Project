package com.ikal.ops.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
public abstract class BrandScopedEntity extends LegalEntityScopedEntity {

    @Column(name = "brand_id", nullable = false, updatable = false)
    protected UUID brandId;

    protected BrandScopedEntity() {
    }

    protected BrandScopedEntity(UUID ikalCompanyId, UUID legalEntityId, UUID brandId) {
        super(ikalCompanyId, legalEntityId);
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
    }

    public boolean belongsToBrand(UUID brandId) {
        return this.brandId != null && this.brandId.equals(brandId);
    }

    public UUID getBrandId() {
        return brandId;
    }
}

