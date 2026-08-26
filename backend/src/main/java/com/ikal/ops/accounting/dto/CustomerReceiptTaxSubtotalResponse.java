package com.ikal.ops.accounting.dto;

import java.math.BigDecimal;

public record CustomerReceiptTaxSubtotalResponse(
        String vatCategory,
        BigDecimal vatRate,
        BigDecimal taxableAmount,
        BigDecimal taxAmount) {
}
