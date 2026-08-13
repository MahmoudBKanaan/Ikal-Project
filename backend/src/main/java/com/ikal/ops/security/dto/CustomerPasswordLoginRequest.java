package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Customer password login using an exact name, email address, or Saudi mobile number. */
public record CustomerPasswordLoginRequest(
        @NotBlank @Size(max = 255) String identifier,
        @NotBlank @Size(max = 1024) String password) {
}
