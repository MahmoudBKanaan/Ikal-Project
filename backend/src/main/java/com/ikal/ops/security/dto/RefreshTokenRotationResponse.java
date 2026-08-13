package com.ikal.ops.security.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record RefreshTokenRotationResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant accessTokenExpiresAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant refreshTokenExpiresAt) {

    public RefreshTokenRotationResponse(
            String refreshToken, String tokenType, Instant refreshTokenExpiresAt) {
        this(null, refreshToken, tokenType, null, refreshTokenExpiresAt);
    }
}
