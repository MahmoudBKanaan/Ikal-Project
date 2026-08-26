package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.AllergenPresenceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record ReplaceProductAllergensRequest(
        @NotNull @Valid List<Assignment> items
) {
    public record Assignment(
            @NotNull UUID allergenId,
            UUID productVariantId,
            @NotNull AllergenPresenceType presenceType
    ) {
    }
}
