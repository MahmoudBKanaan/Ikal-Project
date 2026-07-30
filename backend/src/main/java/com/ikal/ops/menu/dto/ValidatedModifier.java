package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ValidatedModifier(
        UUID modifierId,
        UUID modifierGroupId,
        String nameEn,
        String nameAr,
        BigDecimal priceDelta) {
}
