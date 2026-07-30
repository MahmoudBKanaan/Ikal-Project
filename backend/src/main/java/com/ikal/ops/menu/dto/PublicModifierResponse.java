package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PublicModifierResponse(
        UUID id, UUID modifierGroupId, String nameEn, String nameAr, String displayName,
        BigDecimal priceDelta) {
}
