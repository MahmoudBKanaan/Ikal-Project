package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaudiMobileLoginRequest(
        @NotBlank @Size(max = 50) @NoControlCharacters String phone) {
}
