package com.ikal.ops.menu.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import java.util.UUID;

public record ReorderMenuCategoriesRequest(@NotEmpty List<@Valid Entry> categories) {
    public ReorderMenuCategoriesRequest {
        categories = categories == null ? null : List.copyOf(categories);
    }

    public record Entry(
            @NotNull UUID categoryId,
            UUID parentCategoryId,
            @NotNull @PositiveOrZero Integer sortOrder,
            @NotNull Long version) {
    }
}
