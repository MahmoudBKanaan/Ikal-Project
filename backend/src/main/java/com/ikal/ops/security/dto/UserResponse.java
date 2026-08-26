package com.ikal.ops.security.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(
        UUID id,
        UUID ikalCompanyId,
        String email,
        String phone,
        String displayName,
        UserType userType,
        UserStatus status,
        Boolean mfaEnabled,
        List<UserIdentityResponse> identities,
        String maskedEmail,
        String maskedPhone,
        Instant lastLoginAt,
        Boolean accountLocked,
        Integer activeSessionCount,
        List<String> roleCodes,
        List<UserAssignedScope> assignedScopes
) {
    public UserResponse {
        identities = identities == null ? List.of() : List.copyOf(identities);
        roleCodes = roleCodes == null ? List.of() : List.copyOf(roleCodes);
        assignedScopes = assignedScopes == null ? List.of() : List.copyOf(assignedScopes);
    }

    public UserResponse(
            UUID id,
            UUID ikalCompanyId,
            String email,
            String phone,
            String displayName,
            UserType userType,
            UserStatus status,
            Boolean mfaEnabled,
            List<UserIdentityResponse> identities) {
        this(
                id,
                ikalCompanyId,
                email,
                phone,
                displayName,
                userType,
                status,
                mfaEnabled,
                identities,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                List.of());
    }
}
