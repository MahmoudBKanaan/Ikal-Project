package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record UpdateMenuCategoryRequest(
        UUID parentCategoryId,
        @NotBlank @Size(max = 255) String nameEn,
        @NotBlank @Size(max = 255) String nameAr,
        @NotNull @PositiveOrZero Integer sortOrder,
        @NotNull Long version) {
}
