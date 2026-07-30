package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.security.domain.UserType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Administrator-controlled provisioning request; company, roles and scopes are server-derived. */
public record CreateInternalUserRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 255) @NoControlCharacters String displayName,
        @Size(max = 50) @NoControlCharacters String phone,
        @NotNull UserType userType,
        @NotBlank @Size(min = 12, max = 1024) String temporaryPassword) {
}
