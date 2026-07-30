package com.ikal.ops.order.dto;

import java.util.List;
import java.util.UUID;

/** Item selections only; prices and totals are resolved authoritatively by the order service. */
public record CreateOrderItemCommand(
        UUID menuItemId,
        int quantity,
        List<UUID> modifierIds,
        List<UUID> specificationOptionIds) {
    public CreateOrderItemCommand {
        if (menuItemId == null) throw new IllegalArgumentException("menuItemId is required");
        if (quantity < 1 || quantity > 99) throw new IllegalArgumentException("quantity is invalid");
        modifierIds = modifierIds == null ? List.of() : List.copyOf(modifierIds);
        specificationOptionIds = specificationOptionIds == null
                ? List.of() : List.copyOf(specificationOptionIds);
        if (modifierIds.stream().anyMatch(java.util.Objects::isNull)
                || specificationOptionIds.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("item selections contain null ids");
        }
    }
}
