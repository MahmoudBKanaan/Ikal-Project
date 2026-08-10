package com.ikal.ops.security.dto;

import java.time.Instant;

public record RevokeSessionsResponse(int revokedRefreshTokens, Instant revokedAt) {
}
