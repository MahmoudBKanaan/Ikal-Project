package com.ikal.ops.product.dto;

import com.ikal.ops.product.domain.AllergenStatus;
import java.util.UUID;

public record AllergenResponse(
        UUID id,
        String code,
        String nameEn,
        String nameAr,
        AllergenStatus status
) {
}
