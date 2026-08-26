package com.ikal.ops.accounting.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerReceiptLineResponse(
        UUID id,
        int lineNumber,
        String nameAr,
        String nameEn,
        BigDecimal quantity,
        String unit,
        BigDecimal unitPriceExclusive,
        BigDecimal discount,
        BigDecimal taxableAmount,
        String vatCategory,
        BigDecimal vatRate,
        BigDecimal vatAmount,
        BigDecimal totalInclusive) {
}
