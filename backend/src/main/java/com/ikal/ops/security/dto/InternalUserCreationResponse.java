package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.UserType;
import java.util.UUID;

/** Safe provisioning result; never returns the temporary password or its hash. */
public record InternalUserCreationResponse(
        UUID userId,
        UUID ikalCompanyId,
        String email,
        UserType userType,
        boolean passwordResetRequired,
        boolean companyScopeAssigned) {
}
