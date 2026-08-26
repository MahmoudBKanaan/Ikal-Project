package com.ikal.ops.vat.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record VatReportResponse(
        UUID id,
        UUID legalEntityId,
        LocalDate periodStart,
        LocalDate periodEnd,
        String status,
        BigDecimal outputVat,
        BigDecimal inputVat,
        BigDecimal netVat,
        Instant generatedAt,
        Instant finalizedAt) {
}
