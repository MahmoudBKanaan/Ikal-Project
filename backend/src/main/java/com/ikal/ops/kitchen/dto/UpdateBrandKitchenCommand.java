package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.BrandKitchenStatus;

public record UpdateBrandKitchenCommand(
        BrandKitchenStatus status,
        String statusReason,
        Integer priority,
        Long version
) {
    public UpdateBrandKitchenCommand(BrandKitchenStatus status, String statusReason) {
        this(status, statusReason, null, null);
    }
}
