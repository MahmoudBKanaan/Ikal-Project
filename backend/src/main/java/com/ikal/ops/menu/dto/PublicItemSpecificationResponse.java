package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.SpecificationType;
import java.util.UUID;

public record PublicItemSpecificationResponse(
        UUID id, UUID menuItemId, String nameEn, String nameAr, String displayName,
        SpecificationType type, boolean required, int minSelections, int maxSelections) {
}
