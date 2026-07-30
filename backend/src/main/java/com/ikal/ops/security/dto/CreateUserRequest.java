package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateUserRequest(
        @NotNull UUID ikalCompanyId,
        @NotBlank @Email String email,
        @NotBlank @NoControlCharacters String displayName,
        @NoControlCharacters String phone,
        @NotNull UserType userType,
        @NotNull LoginProvider loginProvider,
        @NotBlank @NoControlCharacters String providerSubject,
        boolean identityVerified
) {
}
