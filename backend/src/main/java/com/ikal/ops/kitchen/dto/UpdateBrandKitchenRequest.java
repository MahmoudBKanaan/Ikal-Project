package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateBrandKitchenRequest(
        @NotNull BrandKitchenStatus status,
        String statusReason
) {
    public UpdateBrandKitchenCommand toCommand() {
        return new UpdateBrandKitchenCommand(status, statusReason);
    }
}
