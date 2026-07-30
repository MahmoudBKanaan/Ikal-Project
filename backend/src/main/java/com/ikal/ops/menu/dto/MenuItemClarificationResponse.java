package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.MenuItemClarificationType;
import java.util.UUID;

public record MenuItemClarificationResponse(
        UUID id,
        UUID sourceMenuItemId,
        UUID targetMenuItemId,
        UUID sourceProductVariantId,
        UUID targetProductVariantId,
        MenuItemClarificationType clarificationType,
        String reason) {
}
