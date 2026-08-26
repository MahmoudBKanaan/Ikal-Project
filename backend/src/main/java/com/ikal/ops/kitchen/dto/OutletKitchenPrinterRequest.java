package com.ikal.ops.kitchen.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OutletKitchenPrinterRequest(
        @NotBlank @Size(max = 120) String displayName,
        @NotBlank @Size(max = 253)
        @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9.-]{0,252}$") String host,
        @Min(1) @Max(65535) int port,
        boolean enabled,
        @Min(0) long version) { }
