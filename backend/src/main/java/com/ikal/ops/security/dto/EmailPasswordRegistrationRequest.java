package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Public registration intentionally has no user-type, role, scope, or company fields. */
public record EmailPasswordRegistrationRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 12, max = 1024) String password,
        @NotBlank @Size(max = 255) @NoControlCharacters String displayName,
        @NotBlank @Size(max = 50) @NoControlCharacters String phone) {
}
