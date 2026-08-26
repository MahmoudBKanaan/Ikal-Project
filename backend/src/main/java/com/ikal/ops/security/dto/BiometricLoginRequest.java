package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record BiometricLoginRequest(
        @NotNull UUID deviceId,
        @NotNull UUID challengeId,
        @NotBlank @Size(min = 32, max = 128) String secret) {}
