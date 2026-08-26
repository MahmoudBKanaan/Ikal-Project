package com.ikal.ops.zatca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Non-secret simulator configuration. Credential material is never accepted by this API. */
public record ZatcaProfileUpdateRequest(
        @NotBlank String environment,
        @NotBlank String status,
        @NotNull Boolean simulation,
        @NotNull Boolean clearanceEnabled,
        @NotNull Boolean reportingEnabled) {}
