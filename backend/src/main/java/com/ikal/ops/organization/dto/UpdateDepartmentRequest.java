package com.ikal.ops.organization.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record UpdateDepartmentRequest(
        UUID parentId,
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        String status
) {
}
