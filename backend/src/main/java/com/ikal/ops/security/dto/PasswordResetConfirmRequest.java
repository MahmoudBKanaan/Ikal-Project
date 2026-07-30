package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetConfirmRequest(
        @NotBlank @Size(max = 512) String token,
        @NotBlank @Size(min = 12, max = 1024) String newPassword) {
}
