package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRotationRequest(
        @NotBlank @Size(max = 512) String refreshToken) {
}
