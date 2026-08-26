package com.ikal.ops.mgmt.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ManagementDocumentResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        String family,
        String documentType,
        String code,
        String nameEn,
        String nameAr,
        String status,
        UUID customerId,
        UUID employeeId,
        UUID orderId,
        UUID parentId,
        String quantity,
        String unitPrice,
        String amount,
        String taxAmount,
        String totalAmount,
        String currency,
        String rate,
        String notes,
        JsonNode attributes,
        Instant issuedAt,
        Instant createdAt,
        Instant updatedAt,
        long version
) {
    public static String money(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
