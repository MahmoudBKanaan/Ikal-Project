package com.ikal.ops.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.UUID;

public record ManagementOrderItemModifierDetail(
        UUID id,
        UUID modifierId,
        String nameEn,
        String nameAr,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal priceDelta) {
}
