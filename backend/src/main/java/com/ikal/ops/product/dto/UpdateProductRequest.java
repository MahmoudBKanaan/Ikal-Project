package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.ProductType;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record UpdateProductRequest(
        UUID productCategoryId,
        Boolean clearCategory,
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        String descriptionEn,
        String descriptionAr,
        ProductType productType,
        String baseUnit,
        String status,
        String statusReason
) {
}
