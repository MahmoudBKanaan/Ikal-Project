package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.ProductCategoryStatus;
import java.util.UUID;

public record ProductCategoryResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID parentId,
        String nameEn,
        String nameAr,
        ProductCategoryStatus status
) {
}
