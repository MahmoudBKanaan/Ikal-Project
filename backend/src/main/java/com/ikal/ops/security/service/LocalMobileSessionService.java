package com.ikal.ops.security.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** Issues a signed short-lived local access credential and a rotating opaque refresh credential. */
@Service
public class LocalMobileSessionService {
    private final LocalMobileAccessTokenService accessTokenService;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenStoreService refreshTokenStoreService;
    private final Clock clock;

    @Autowired
    public LocalMobileSessionService(
            LocalMobileAccessTokenService accessTokenService,
            RefreshTokenGenerator refreshTokenGenerator,
            RefreshTokenStoreService refreshTokenStoreService) {
        this(accessTokenService, refreshTokenGenerator, refreshTokenStoreService, Clock.systemUTC());
    }

    LocalMobileSessionService(
            LocalMobileAccessTokenService accessTokenService,
            RefreshTokenGenerator refreshTokenGenerator,
            RefreshTokenStoreService refreshTokenStoreService,
            Clock clock) {
        this.accessTokenService = Objects.requireNonNull(accessTokenService, "accessTokenService is required");
        this.refreshTokenGenerator = Objects.requireNonNull(refreshTokenGenerator, "refreshTokenGenerator is required");
        this.refreshTokenStoreService = Objects.requireNonNull(refreshTokenStoreService, "refreshTokenStoreService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public Optional<LocalMobileSession> issue(UUID userId) {
        if (!accessTokenService.isEnabled()) return Optional.empty();
        Instant issuedAt = Instant.now(clock);
        Instant refreshExpiresAt = issuedAt.plus(RefreshTokenRotationService.REFRESH_TOKEN_TTL);
        String refreshToken = refreshTokenGenerator.generate();
        refreshTokenStoreService.store(
                userId, refreshToken, UUID.randomUUID(), issuedAt, refreshExpiresAt);
        LocalMobileAccessTokenService.AccessCredential access = accessTokenService.issue(userId);
        return Optional.of(new LocalMobileSession(
                access.token(), refreshToken, access.tokenType(), access.expiresAt(), refreshExpiresAt));
    }

    public record LocalMobileSession(
            String accessToken,
            String refreshToken,
            String tokenType,
            Instant accessTokenExpiresAt,
            Instant refreshTokenExpiresAt) {}
}
