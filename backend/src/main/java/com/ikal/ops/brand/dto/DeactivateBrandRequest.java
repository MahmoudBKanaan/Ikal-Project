package com.ikal.ops.brand.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;

public record DeactivateBrandRequest(
        @NotBlank @NoControlCharacters String reason
) {
}
