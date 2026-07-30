package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.MenuCategoryStatus;
import java.util.UUID;

public record MenuCategoryResponse(
        UUID id,
        UUID menuId,
        UUID parentCategoryId,
        String nameEn,
        String nameAr,
        Integer sortOrder,
        MenuCategoryStatus status
) {
}
