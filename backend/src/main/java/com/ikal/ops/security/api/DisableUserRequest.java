package com.ikal.ops.security.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DisableUserRequest(
        @NotBlank @Size(max = 255) String reason) {
}
