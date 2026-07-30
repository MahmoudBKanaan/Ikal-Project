package com.ikal.ops.kitchen.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateBrandKitchenRequest(
        @NotNull UUID brandId,
        @NotNull UUID kitchenId
) {
    public CreateBrandKitchenCommand toCommand() {
        return new CreateBrandKitchenCommand(brandId, kitchenId);
    }
}
