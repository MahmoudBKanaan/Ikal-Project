package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.ModifierStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record ModifierResponse(
        UUID id,
        UUID modifierGroupId,
        String nameEn,
        String nameAr,
        BigDecimal priceDelta,
        ModifierStatus status,
        Long version) {
    public ModifierResponse(UUID id, UUID modifierGroupId, String nameEn, String nameAr,
            BigDecimal priceDelta, ModifierStatus status) {
        this(id, modifierGroupId, nameEn, nameAr, priceDelta, status, null);
    }
}
