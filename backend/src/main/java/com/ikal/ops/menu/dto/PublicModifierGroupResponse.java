package com.ikal.ops.menu.dto;

import java.util.UUID;

public record PublicModifierGroupResponse(
        UUID id, UUID brandId, String nameEn, String nameAr, String displayName,
        boolean required, Integer minSelections, Integer maxSelections) {
}
