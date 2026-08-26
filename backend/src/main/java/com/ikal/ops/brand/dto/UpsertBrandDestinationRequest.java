package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandDestinationStatus;
import com.ikal.ops.brand.domain.BrandDestinationType;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpsertBrandDestinationRequest(
        @NotNull BrandDestinationType destinationType,
        @NotBlank @NoControlCharacters String url,
        @NotBlank @NoControlCharacters String labelEn,
        @NotBlank @NoControlCharacters String labelAr,
        @NotNull @PositiveOrZero Integer sortOrder,
        BrandDestinationStatus status,
        Long version
) {}
