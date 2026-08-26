package com.ikal.ops.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateDepartmentRequest(
        @NotNull UUID ikalCompanyId,
        @NotNull UUID legalEntityId,
        UUID brandId,
        UUID parentId,
        @NotBlank String code,
        @NotBlank String nameEn,
        @NotBlank String nameAr
) {
}
