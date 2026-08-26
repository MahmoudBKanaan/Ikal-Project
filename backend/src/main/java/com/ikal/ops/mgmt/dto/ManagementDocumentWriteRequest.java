package com.ikal.ops.mgmt.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record ManagementDocumentWriteRequest(
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        String documentType,
        String code,
        @NotBlank String nameEn,
        @NotBlank String nameAr,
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
        String reason
) {
}
