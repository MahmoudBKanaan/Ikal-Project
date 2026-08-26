package com.ikal.ops.accounting.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CustomerReceiptResponse(
        UUID id,
        UUID orderId,
        String invoiceNumber,
        UUID invoiceUuid,
        String invoiceType,
        String status,
        Instant issuedAt,
        String currency,
        BigDecimal taxExclusiveTotal,
        BigDecimal discountTotal,
        BigDecimal deliveryCharge,
        BigDecimal taxTotal,
        BigDecimal taxInclusiveTotal,
        BigDecimal payableAmount,
        String paymentMethod,
        String orderNumber,
        String supplierLegalNameAr,
        String supplierLegalNameEn,
        String supplierVatNumber,
        boolean simulation,
        String documentTitleAr,
        String documentTitleEn,
        List<CustomerReceiptLineResponse> lines,
        List<CustomerReceiptTaxSubtotalResponse> taxSubtotals) {
}
