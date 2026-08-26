package com.ikal.ops.menu.dto;

import java.util.UUID;

public record PublicMenuCategoryResponse(
        UUID id, UUID menuId, UUID parentCategoryId, String nameEn, String nameAr,
        String displayName, String iconUrl, Integer sortOrder) {

    public PublicMenuCategoryResponse(UUID id, UUID menuId, UUID parentCategoryId,
            String nameEn, String nameAr, String displayName, Integer sortOrder) {
        this(id, menuId, parentCategoryId, nameEn, nameAr, displayName, null, sortOrder);
    }
}
