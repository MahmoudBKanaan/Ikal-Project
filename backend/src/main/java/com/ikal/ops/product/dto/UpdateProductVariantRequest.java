package com.ikal.ops.product.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateProductVariantRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        String sku,
        String barcode,
        String unit,
        String status,
        String statusReason
) {
}
