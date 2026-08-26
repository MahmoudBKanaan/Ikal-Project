package com.ikal.ops.kitchen.dto;

import java.util.UUID;

public record CreateBrandKitchenCommand(
        UUID brandId,
        UUID kitchenId,
        int priority
) {
    public CreateBrandKitchenCommand(UUID brandId, UUID kitchenId) {
        this(brandId, kitchenId, 0);
    }
}
