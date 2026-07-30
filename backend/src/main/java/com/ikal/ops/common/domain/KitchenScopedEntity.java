package com.ikal.ops.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
public abstract class KitchenScopedEntity extends BrandScopedEntity {

    @Column(name = "kitchen_id", nullable = false, updatable = false)
    protected UUID kitchenId;

    protected KitchenScopedEntity() {
    }

    protected KitchenScopedEntity(UUID ikalCompanyId, UUID legalEntityId, UUID brandId, UUID kitchenId) {
        super(ikalCompanyId, legalEntityId, brandId);
        this.kitchenId = Objects.requireNonNull(kitchenId, "kitchenId is required");
    }

    public boolean belongsToKitchen(UUID kitchenId) {
        return this.kitchenId != null && this.kitchenId.equals(kitchenId);
    }

    public UUID getKitchenId() {
        return kitchenId;
    }
}

