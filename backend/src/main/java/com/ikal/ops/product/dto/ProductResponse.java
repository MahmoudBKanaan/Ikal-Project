package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.ProductStatus;
import com.ikal.ops.product.domain.ProductType;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID productCategoryId,
        String nameEn,
        String nameAr,
        String descriptionEn,
        String descriptionAr,
        ProductType productType,
        String baseUnit,
        ProductStatus status) {
}
