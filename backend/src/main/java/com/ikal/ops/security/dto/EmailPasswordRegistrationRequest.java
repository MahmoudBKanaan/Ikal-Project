package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

/** Public registration intentionally has no user-type, role, scope, or company fields. */
public record EmailPasswordRegistrationRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 1024) String password,
        @NotBlank @Size(min = 2, max = 255) @NoControlCharacters String displayName,
        @NotBlank @Pattern(regexp = "^\\+9665[0-9]{8}$") @Size(max = 50) @NoControlCharacters String phone,
        @AssertTrue boolean consentAccepted) {

    public EmailPasswordRegistrationRequest(
            String email, String password, String displayName, String phone) {
        this(email, password, displayName, phone, true);
    }
}
