package com.ikal.ops.organization.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateDepartmentRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        String status
) {
}
