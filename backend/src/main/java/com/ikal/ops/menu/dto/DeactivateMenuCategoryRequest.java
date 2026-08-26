package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;

public record DeactivateMenuCategoryRequest(
        @NotBlank @Size(max = 500) String reason,
        @NotNull Long version) {
}
