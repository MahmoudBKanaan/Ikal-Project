package com.ikal.ops.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateRecipeRequest(
        @NotNull UUID productVariantId,
        @NotNull BigDecimal yieldQuantity,
        @NotBlank String yieldUnit,
        @NotEmpty @Valid List<Line> lines
) {
    public record Line(
            @NotNull UUID inventoryItemId,
            @NotNull BigDecimal quantity,
            @NotBlank String unit
    ) {
    }
}
