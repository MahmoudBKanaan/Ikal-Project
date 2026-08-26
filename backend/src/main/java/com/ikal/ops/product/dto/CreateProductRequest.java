package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.ProductType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateProductRequest(
        @NotNull UUID ikalCompanyId,
        UUID productCategoryId,
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        String descriptionEn,
        String descriptionAr,
        @NotNull ProductType productType,
        @NotBlank String baseUnit
) {
}
