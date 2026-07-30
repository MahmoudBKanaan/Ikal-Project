package com.ikal.ops.organization.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;

public record UpdateCompanyRequest(
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String nameEn,
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String nameAr,
        @NotBlank @NoControlCharacters @CodePointLength(max = 80) String timezone,
        @NotBlank @NoControlCharacters @CodePointLength(min = 3, max = 3) String defaultCurrency
) {
}
