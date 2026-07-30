package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.BrandKitchenStatus;

public record UpdateBrandKitchenCommand(
        BrandKitchenStatus status,
        String statusReason
) {
}
