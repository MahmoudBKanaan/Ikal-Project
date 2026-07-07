package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.UserStatus;
import java.util.UUID;

public record UserResponse(
        UUID id,
        UUID ikalCompanyId,
        String identityProviderSubject,
        String email,
        String phone,
        String displayName,
        UserStatus status,
        boolean mfaEnabled
) {
}
