package com.ikal.ops.menu.dto;

import java.util.UUID;

public record MenuItemModifierGroupResponse(
        UUID id,
        UUID menuItemId,
        UUID modifierGroupId,
        Integer sortOrder,
        Long version) {
    public MenuItemModifierGroupResponse(UUID id, UUID menuItemId, UUID modifierGroupId, Integer sortOrder) {
        this(id, menuItemId, modifierGroupId, sortOrder, null);
    }
}
