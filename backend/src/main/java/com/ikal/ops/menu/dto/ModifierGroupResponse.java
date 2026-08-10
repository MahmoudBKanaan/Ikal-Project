package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.ModifierGroupStatus;
import java.util.UUID;

public record ModifierGroupResponse(
        UUID id,
        UUID brandId,
        String nameEn,
        String nameAr,
        boolean required,
        Integer minSelections,
        Integer maxSelections,
        ModifierGroupStatus status,
        Long version) {
    public ModifierGroupResponse(UUID id, UUID brandId, String nameEn, String nameAr,
            boolean required, Integer minSelections, Integer maxSelections, ModifierGroupStatus status) {
        this(id, brandId, nameEn, nameAr, required, minSelections, maxSelections, status, null);
    }
}
