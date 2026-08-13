package com.ikal.ops.security.dto;

import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import java.util.Set;
import java.util.UUID;

/** Server-authoritative current-user session projection; contains no credential material. */
public record CurrentUserSessionResponse(
        UUID userId,
        UUID ikalCompanyId,
        UserType userType,
        UserStatus status,
        boolean mfaEnabled,
        Set<String> effectivePermissions,
        Set<ResolvedScope> resolvedScopes) {

    public CurrentUserSessionResponse {
        effectivePermissions = Set.copyOf(effectivePermissions);
        resolvedScopes = Set.copyOf(resolvedScopes);
    }
}
