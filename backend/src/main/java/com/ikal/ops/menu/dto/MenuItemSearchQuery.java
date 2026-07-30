package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.MenuItemStatus;
import java.util.UUID;

public record MenuItemSearchQuery(
        UUID brandId,
        UUID menuId,
        UUID menuCategoryId,
        MenuItemStatus status,
        String query) {
}
