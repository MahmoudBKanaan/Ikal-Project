package com.ikal.ops.kitchen.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateBrandKitchenRequest(
        @NotNull UUID brandId,
        @NotNull UUID kitchenId,
        @jakarta.validation.constraints.PositiveOrZero Integer priority
) {
    public CreateBrandKitchenCommand toCommand() {
        return new CreateBrandKitchenCommand(brandId, kitchenId, priority == null ? 0 : priority);
    }
}
