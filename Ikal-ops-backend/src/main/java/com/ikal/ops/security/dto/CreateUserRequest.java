package com.ikal.ops.security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateUserRequest(
        @NotNull UUID ikalCompanyId,
        @NotBlank String identityProviderSubject,
        @NotBlank @Email String email,
        @NotBlank String displayName,
        String phone
) {
}
