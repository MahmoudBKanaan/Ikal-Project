package com.ikal.ops.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ManagementOrderItemModifierDetail(
        UUID id,
        UUID modifierId,
        String nameEn,
        String nameAr,
        BigDecimal priceDelta) {
}
