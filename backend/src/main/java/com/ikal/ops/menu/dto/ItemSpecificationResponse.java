package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.SpecificationType;
import java.util.UUID;

public record ItemSpecificationResponse(
        UUID id,
        UUID menuItemId,
        String nameEn,
        String nameAr,
        SpecificationType type,
        boolean required) {
}
