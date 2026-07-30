package com.ikal.ops.security.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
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
        List<UserIdentityResponse> identities
) {
}
