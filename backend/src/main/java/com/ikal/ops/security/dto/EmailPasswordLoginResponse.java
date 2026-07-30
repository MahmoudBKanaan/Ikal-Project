package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.UserType;
import java.util.UUID;

/** Safe result of local credential authentication; never contains password or credential hashes. */
public record EmailPasswordLoginResponse(
        UUID userId,
        UUID ikalCompanyId,
        UserType userType,
        boolean mfaRequired,
        boolean passwordResetRequired) {
}
