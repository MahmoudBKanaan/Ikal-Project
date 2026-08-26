package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.Objects;
import java.util.UUID;

public record CreateMenuCategoryRequest(
        @NotNull UUID menuId,
        UUID parentCategoryId,
        @NotBlank @Size(max = 255) String nameEn,
        @NotBlank @Size(max = 255) String nameAr,
        String iconFileId,
        @NotNull @PositiveOrZero Integer sortOrder) {

    public CreateMenuCategoryRequest(UUID menuId, UUID parentCategoryId, String nameEn,
            String nameAr, Integer sortOrder) {
        this(menuId, parentCategoryId, nameEn, nameAr, null, sortOrder);
    }

    public CreateMenuCategoryRequest boundToMenu(UUID pathMenuId) {
        Objects.requireNonNull(pathMenuId, "menuId is required");
        if (!pathMenuId.equals(menuId)) {
            throw new IllegalArgumentException("menuId path and body must match");
        }
        return this;
    }
}
