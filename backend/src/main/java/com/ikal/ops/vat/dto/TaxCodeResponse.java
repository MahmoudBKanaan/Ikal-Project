package com.ikal.ops.vat.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TaxCodeResponse(
        UUID id,
        UUID legalEntityId,
        String code,
        BigDecimal rate,
        String taxType,
        String category,
        LocalDate validFrom,
        LocalDate validTo,
        String status) {
}
