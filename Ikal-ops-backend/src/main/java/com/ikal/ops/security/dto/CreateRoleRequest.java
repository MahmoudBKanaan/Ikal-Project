package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateRoleRequest(
        @NotNull UUID ikalCompanyId,
        @NotBlank String code,
        @NotBlank String nameEn,
        String nameAr
) {
}
