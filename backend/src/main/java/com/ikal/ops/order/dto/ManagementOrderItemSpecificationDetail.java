package com.ikal.ops.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.UUID;

/** Immutable order-time specification option and price-delta snapshot. */
public record ManagementOrderItemSpecificationDetail(
        UUID id,
        UUID specificationId,
        UUID optionId,
        String specificationNameEn,
        String specificationNameAr,
        String optionNameEn,
        String optionNameAr,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal priceDelta) {
}
