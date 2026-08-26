package com.ikal.ops.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterCustomerPushDeviceRequest(
        @NotBlank @Size(max = 512)
        @Pattern(regexp = "^(Exponent|Expo)PushToken\\[[A-Za-z0-9_-]+\\]$")
        String token,
        @NotBlank @Pattern(regexp = "^(ANDROID|IOS)$") String platform,
        @NotBlank @Pattern(regexp = "^(ar|en)$") String locale) {
}
