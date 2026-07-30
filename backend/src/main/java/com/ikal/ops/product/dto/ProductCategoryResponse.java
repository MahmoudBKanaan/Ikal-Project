package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.ProductCategoryStatus;
import java.util.UUID;

public record ProductCategoryResponse(
        UUID id,
        UUID ikalCompanyId,
        String nameEn,
        String nameAr,
        ProductCategoryStatus status
) {
}
