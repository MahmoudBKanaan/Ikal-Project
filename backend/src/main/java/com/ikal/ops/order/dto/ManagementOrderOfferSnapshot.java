package com.ikal.ops.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.UUID;

public record ManagementOrderOfferSnapshot(
        UUID offerId,
        String code,
        String titleEn,
        String titleAr,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal discountAmount,
        String explanationEn,
        String explanationAr) {
}
