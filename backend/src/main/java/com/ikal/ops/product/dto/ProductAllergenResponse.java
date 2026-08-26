package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.AllergenPresenceType;
import java.util.UUID;

public record ProductAllergenResponse(
        UUID id,
        UUID productId,
        UUID productVariantId,
        UUID allergenId,
        AllergenPresenceType presenceType
) {
}
