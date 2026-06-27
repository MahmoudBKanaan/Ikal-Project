package com.edrak.ops.common.domain;

import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

@MappedSuperclass
public abstract class KitchenScopedEntity extends BrandScopedEntity {

    protected UUID kitchenId;

    public boolean belongsToKitchen(UUID kitchenId) {
        return this.kitchenId != null && this.kitchenId.equals(kitchenId);
    }
}

