package com.ikal.ops.product.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record UpdateProductCategoryRequest(
        UUID parentId,
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        String status
) {
}
