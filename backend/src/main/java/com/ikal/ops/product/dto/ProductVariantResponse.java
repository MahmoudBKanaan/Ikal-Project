package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.ProductVariantStatus;
import java.util.UUID;

public record ProductVariantResponse(
        UUID id,
        UUID productId,
        String nameEn,
        String nameAr,
        String sku,
        ProductVariantStatus status
) {
}
