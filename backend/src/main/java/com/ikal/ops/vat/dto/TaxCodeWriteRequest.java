package com.ikal.ops.vat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TaxCodeWriteRequest(
        @NotNull UUID legalEntityId,
        @NotBlank String code,
        @NotNull BigDecimal rate,
        @NotBlank String taxType,
        @NotBlank String category,
        @NotNull LocalDate validFrom,
        LocalDate validTo,
        @NotBlank String status) {
}
