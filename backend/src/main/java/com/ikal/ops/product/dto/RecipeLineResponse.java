package com.ikal.ops.product.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RecipeLineResponse(
        UUID id,
        UUID inventoryItemId,
        BigDecimal quantity,
        String unit
) {
}
