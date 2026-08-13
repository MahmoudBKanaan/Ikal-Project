package com.ikal.ops.security.dto;

import java.util.UUID;
import java.time.Instant;

/** Safe customer authentication result; contains no credential or token material. */
public record CustomerLoginResponse(
        UUID userId,
        UUID customerId,
        UUID ikalCompanyId,
        boolean passwordResetRequired,
        String accessToken,
        String refreshToken,
        String tokenType,
        Instant accessTokenExpiresAt,
        Instant refreshTokenExpiresAt) {

    public CustomerLoginResponse(
            UUID userId, UUID customerId, UUID ikalCompanyId, boolean passwordResetRequired) {
        this(userId, customerId, ikalCompanyId, passwordResetRequired, null, null, null, null, null);
    }
}
