package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeactivateMenuCategoryRequest(@NotBlank @Size(max = 500) String reason) {
}
