package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.PasswordResetConfirmResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consumes a one-time reset token, rotates the password, and invalidates existing sessions. */
@Service
public class PasswordResetConfirmService {
    private static final String AUTHENTICATION_FAILED = "Authentication failed";
    private static final String REFRESH_REVOCATION_REASON = "PASSWORD_RESET";

    private final PasswordResetTokenService tokenService;
    private final PasswordCredentialService credentialService;
    private final AppUserRepository appUserRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public PasswordResetConfirmService(
            PasswordResetTokenService tokenService,
            PasswordCredentialService credentialService,
            AppUserRepository appUserRepository,
            RefreshTokenRepository refreshTokenRepository) {
        this(tokenService, credentialService, appUserRepository, refreshTokenRepository, Clock.systemUTC());
    }

    PasswordResetConfirmService(
            PasswordResetTokenService tokenService,
            PasswordCredentialService credentialService,
            AppUserRepository appUserRepository,
            RefreshTokenRepository refreshTokenRepository,
            Clock clock) {
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService is required");
        this.credentialService = Objects.requireNonNull(credentialService, "credentialService is required");
        this.appUserRepository = Objects.requireNonNull(appUserRepository, "appUserRepository is required");
        this.refreshTokenRepository = Objects.requireNonNull(refreshTokenRepository, "refreshTokenRepository is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public PasswordResetConfirmResponse confirm(String rawToken, String newPassword) {
        Instant confirmedAt = Instant.now(clock);
        PasswordResetToken consumed;
        try {
            consumed = tokenService.consume(rawToken, confirmedAt);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new BadCredentialsException(AUTHENTICATION_FAILED);
        }

        boolean accountActive = appUserRepository.findById(consumed.getUserId())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE && !user.isDeleted())
                .isPresent();
        if (!accountActive) {
            throw new BadCredentialsException(AUTHENTICATION_FAILED);
        }

        credentialService.setPassword(consumed.getUserId(), newPassword, confirmedAt, false);
        List<RefreshToken> activeSessions =
                refreshTokenRepository.findByUserIdAndRevokedAtIsNull(consumed.getUserId());
        activeSessions.forEach(token -> token.revoke(confirmedAt, REFRESH_REVOCATION_REASON));
        refreshTokenRepository.saveAll(activeSessions);
        return new PasswordResetConfirmResponse(true);
    }
}
