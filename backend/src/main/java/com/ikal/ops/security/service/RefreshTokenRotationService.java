package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.RefreshTokenRotationResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One-time refresh-token rotation with family-wide replay response. */
@Service
public class RefreshTokenRotationService {
    static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(30);
    private static final String AUTHENTICATION_FAILED = "Authentication failed";
    private static final String REUSE_REASON = "REUSE_DETECTED";

    private final RefreshTokenRepository repository;
    private final AppUserRepository appUserRepository;
    private final RefreshTokenHashService hashService;
    private final RefreshTokenGenerator generator;
    private final LocalMobileAccessTokenService accessTokenService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public RefreshTokenRotationService(
            RefreshTokenRepository repository,
            AppUserRepository appUserRepository,
            RefreshTokenHashService hashService,
            RefreshTokenGenerator generator,
            LocalMobileAccessTokenService accessTokenService) {
        this(repository, appUserRepository, hashService, generator, accessTokenService, Clock.systemUTC());
    }

    RefreshTokenRotationService(
            RefreshTokenRepository repository,
            AppUserRepository appUserRepository,
            RefreshTokenHashService hashService,
            RefreshTokenGenerator generator,
            Clock clock) {
        this(repository, appUserRepository, hashService, generator,
                new LocalMobileAccessTokenService(false, "", Duration.ofMinutes(15), clock), clock);
    }

    RefreshTokenRotationService(
            RefreshTokenRepository repository,
            AppUserRepository appUserRepository,
            RefreshTokenHashService hashService,
            RefreshTokenGenerator generator,
            LocalMobileAccessTokenService accessTokenService,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.appUserRepository = Objects.requireNonNull(appUserRepository, "appUserRepository is required");
        this.hashService = Objects.requireNonNull(hashService, "hashService is required");
        this.generator = Objects.requireNonNull(generator, "generator is required");
        this.accessTokenService = Objects.requireNonNull(accessTokenService, "accessTokenService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public RefreshTokenRotationResponse rotate(String presentedToken) {
        String presentedHash = hashService.hash(presentedToken);
        RefreshToken current = repository.findLockedByTokenHash(presentedHash)
                .orElseThrow(RefreshTokenRotationService::failure);
        Instant now = Instant.now(clock);

        if (current.getRevokedAt() != null) {
            revokeTokenFamily(current, now);
            throw failure();
        }
        if (!current.isUsableAt(now)) throw failure();
        boolean accountActive = appUserRepository.findById(current.getUserId())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE && !user.isDeleted())
                .isPresent();
        if (!accountActive) {
            current.revoke(now, "ACCOUNT_NOT_ACTIVE");
            repository.save(current);
            throw failure();
        }

        String rawReplacement = generator.generate();
        Instant expiresAt = now.plus(REFRESH_TOKEN_TTL);
        RefreshToken replacement = repository.save(new RefreshToken(
                current.getUserId(),
                hashService.hash(rawReplacement),
                current.getTokenFamilyId(),
                now,
                expiresAt));
        current.rotate(replacement.getId(), now);
        repository.save(current);
        if (accessTokenService.isEnabled()) {
            LocalMobileAccessTokenService.AccessCredential access =
                    accessTokenService.issue(current.getUserId());
            return new RefreshTokenRotationResponse(
                    access.token(), rawReplacement, access.tokenType(), access.expiresAt(), expiresAt);
        }
        return new RefreshTokenRotationResponse(rawReplacement, "Bearer", expiresAt);
    }

    private void revokeTokenFamily(RefreshToken reused, Instant revokedAt) {
        List<RefreshToken> family = repository.findByTokenFamilyId(reused.getTokenFamilyId());
        family.stream()
                .filter(token -> token.getRevokedAt() == null)
                .forEach(token -> token.revoke(revokedAt, REUSE_REASON));
        repository.saveAll(family);
    }

    private static BadCredentialsException failure() {
        return new BadCredentialsException(AUTHENTICATION_FAILED);
    }
}
