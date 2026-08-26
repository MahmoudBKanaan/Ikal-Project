package com.ikal.ops.kitchen.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpsertKitchenStationRequest(
        @NotBlank @NoControlCharacters String nameEn,
        @NotBlank @NoControlCharacters String nameAr,
        @NotNull @PositiveOrZero Integer sortOrder,
        Long version
) {}
