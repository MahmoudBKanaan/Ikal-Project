package com.ikal.ops.delivery.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CourierCreateRequest(@NotNull UUID outletId, UUID employeeId, UUID userId,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9_-]{0,79}") String code,
        @NotBlank @Size(max = 255) String displayName) {}
