package com.ikal.ops.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateProductCategoryRequest(
        @NotNull UUID ikalCompanyId,
        UUID parentId,
        @NotBlank String nameEn,
        @NotBlank String nameAr
) {
}
