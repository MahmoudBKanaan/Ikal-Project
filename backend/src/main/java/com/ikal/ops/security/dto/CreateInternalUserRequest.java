package com.ikal.ops.security.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.security.domain.UserType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/** Administrator-controlled provisioning request; tenancy is derived, access is selected explicitly. */
public record CreateInternalUserRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 255) @NoControlCharacters String displayName,
        @Size(max = 50) @NoControlCharacters String phone,
        @NotNull UserType userType,
        @NotBlank @Size(min = 8, max = 1024) String temporaryPassword,
        Set<UUID> roleIds,
        Set<UUID> accessScopeIds) {

    public CreateInternalUserRequest {
        roleIds = roleIds == null ? Set.of() : Set.copyOf(roleIds);
        accessScopeIds = accessScopeIds == null ? Set.of() : Set.copyOf(accessScopeIds);
    }

    /** Compatibility constructor for workflows which intentionally create a tenant-only account. */
    public CreateInternalUserRequest(
            String email, String displayName, String phone, UserType userType, String temporaryPassword) {
        this(email, displayName, phone, userType, temporaryPassword, Set.of(), Set.of());
    }
}
