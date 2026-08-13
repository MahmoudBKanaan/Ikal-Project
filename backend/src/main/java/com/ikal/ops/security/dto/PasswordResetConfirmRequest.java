package com.ikal.ops.security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetConfirmRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 512) String token,
        @NotBlank @Size(min = 8, max = 1024) String newPassword) {
}
