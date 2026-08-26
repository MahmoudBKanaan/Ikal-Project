package com.ikal.ops.kitchen.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignBrandKitchenRequest(
        @NotNull UUID brandId,
        @jakarta.validation.constraints.PositiveOrZero Integer priority) {
    public CreateBrandKitchenCommand toCommand(UUID kitchenId) {
        return new CreateBrandKitchenCommand(brandId, kitchenId, priority == null ? 0 : priority);
    }
}
