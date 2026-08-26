package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.RecipeStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RecipeResponse(
        UUID id,
        UUID productId,
        UUID productVariantId,
        BigDecimal yieldQuantity,
        String yieldUnit,
        int recipeVersion,
        RecipeStatus status,
        List<RecipeLineResponse> lines
) {
}
