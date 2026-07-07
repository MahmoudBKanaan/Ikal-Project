package com.ikal.ops.organization.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateCompanyRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotBlank String timezone,
        @NotBlank String defaultCurrency
) {
}
