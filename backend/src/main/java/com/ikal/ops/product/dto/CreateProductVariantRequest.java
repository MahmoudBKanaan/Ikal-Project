package com.ikal.ops.product.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateProductVariantRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotBlank String sku,
        String barcode,
        String unit
) {
}
