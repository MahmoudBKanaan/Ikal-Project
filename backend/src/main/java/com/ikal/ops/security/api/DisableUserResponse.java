package com.ikal.ops.security.api;

import com.ikal.ops.security.domain.UserStatus;
import java.util.UUID;

public record DisableUserResponse(
        UUID userId,
        UserStatus status,
        int revokedRefreshTokens) {
}
