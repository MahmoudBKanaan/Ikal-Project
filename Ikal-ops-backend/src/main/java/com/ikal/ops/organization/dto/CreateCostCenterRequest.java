package com.ikal.ops.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateCostCenterRequest(
        @NotNull UUID legalEntityId,
        UUID brandId,
        @NotBlank String code,
        @NotBlank String nameEn,
        @NotBlank String nameAr
) {
}
