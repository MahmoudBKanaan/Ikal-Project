package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record EnrollBiometricDeviceRequest(
        @NotNull UUID deviceId,
        @NotBlank @Size(min = 32, max = 128) String secret,
        @NotBlank @Size(max = 16) String platform,
        @Size(max = 80) String deviceLabel) {}
