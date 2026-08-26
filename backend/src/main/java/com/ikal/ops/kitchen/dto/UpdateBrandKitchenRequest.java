package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateBrandKitchenRequest(
        @NotNull BrandKitchenStatus status,
        String statusReason,
        @jakarta.validation.constraints.PositiveOrZero Integer priority,
        Long version
) {
    public UpdateBrandKitchenCommand toCommand() {
        return new UpdateBrandKitchenCommand(status, statusReason, priority, version);
    }
}
