package com.ikal.ops.vat.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;

public record GenerateVatReportRequest(
        @NotNull UUID legalEntityId,
        @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd) {}
