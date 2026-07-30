package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import java.util.UUID;

public record BrandKitchenResponse(
        UUID id,
        UUID brandId,
        UUID kitchenId,
        BrandKitchenStatus status
) {

    public static BrandKitchenResponse from(BrandKitchen brandKitchen) {
        return new BrandKitchenResponse(
                brandKitchen.getId(),
                brandKitchen.getBrandId(),
                brandKitchen.getKitchenId(),
                brandKitchen.getStatus());
    }
}
