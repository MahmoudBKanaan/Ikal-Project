package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.MenuItemClarificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ClarifyMenuItemsRequest(
        @NotNull UUID targetMenuItemId,
        UUID sourceProductVariantId,
        UUID targetProductVariantId,
        @NotNull MenuItemClarificationType clarificationType,
        @NotBlank String reason) {

    public ClarifyMenuItemsCommand toCommand() {
        return new ClarifyMenuItemsCommand(
                targetMenuItemId,
                sourceProductVariantId,
                targetProductVariantId,
                clarificationType,
                reason);
    }
}
