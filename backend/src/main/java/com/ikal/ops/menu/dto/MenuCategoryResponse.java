package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.MenuCategoryStatus;
import java.util.UUID;

public record MenuCategoryResponse(
        UUID id,
        UUID menuId,
        UUID parentCategoryId,
        String nameEn,
        String nameAr,
        String iconFileId,
        Integer sortOrder,
        MenuCategoryStatus status,
        Long version
) {
    public MenuCategoryResponse(
            UUID id,
            UUID menuId,
            UUID parentCategoryId,
            String nameEn,
            String nameAr,
            Integer sortOrder,
            MenuCategoryStatus status) {
        this(id, menuId, parentCategoryId, nameEn, nameAr, null,
                sortOrder, status, null);
    }

    public MenuCategoryResponse(
            UUID id,
            UUID menuId,
            UUID parentCategoryId,
            String nameEn,
            String nameAr,
            Integer sortOrder,
            MenuCategoryStatus status,
            Long version) {
        this(id, menuId, parentCategoryId, nameEn, nameAr, null,
                sortOrder, status, version);
    }
}
