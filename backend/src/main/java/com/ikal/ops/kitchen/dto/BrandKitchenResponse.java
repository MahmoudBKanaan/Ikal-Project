package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import java.util.UUID;

public record BrandKitchenResponse(
        UUID id,
        UUID brandId,
        UUID kitchenId,
        BrandKitchenStatus status,
        int priority,
        Long version
) {
    public BrandKitchenResponse(UUID id, UUID brandId, UUID kitchenId, BrandKitchenStatus status) {
        this(id, brandId, kitchenId, status, 0, null);
    }

    public static BrandKitchenResponse from(BrandKitchen brandKitchen) {
        return new BrandKitchenResponse(
                brandKitchen.getId(),
                brandKitchen.getBrandId(),
                brandKitchen.getKitchenId(),
                brandKitchen.getStatus(),
                brandKitchen.getPriority(),
                brandKitchen.getVersion());
    }
}
