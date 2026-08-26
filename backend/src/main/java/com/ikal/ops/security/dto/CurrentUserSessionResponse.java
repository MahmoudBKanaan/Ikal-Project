package com.ikal.ops.security.dto;

import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Server-authoritative current-user session projection; contains no credential material. */
public record CurrentUserSessionResponse(
        UUID userId,
        UUID ikalCompanyId,
        String ikalCompanyNameEn,
        String ikalCompanyNameAr,
        UserType userType,
        UserStatus status,
        boolean mfaEnabled,
        boolean devControlsAvailable,
        Set<String> effectivePermissions,
        Set<ResolvedScope> resolvedScopes) {

    public CurrentUserSessionResponse {
        Objects.requireNonNull(ikalCompanyNameEn, "ikalCompanyNameEn is required");
        Objects.requireNonNull(ikalCompanyNameAr, "ikalCompanyNameAr is required");
        if (ikalCompanyNameEn.isBlank() || ikalCompanyNameAr.isBlank()) {
            throw new IllegalArgumentException("ikal company names must be non-blank");
        }
        effectivePermissions = Set.copyOf(effectivePermissions);
        resolvedScopes = Set.copyOf(resolvedScopes);
    }
}
