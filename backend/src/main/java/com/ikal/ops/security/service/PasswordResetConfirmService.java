package com.ikal.ops.security.service;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.PasswordResetConfirmResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.exception.PasswordResetException;
import com.ikal.ops.security.exception.CustomerLoginException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consumes a one-time reset token, rotates the password, and invalidates existing sessions. */
@Service
public class PasswordResetConfirmService {
    private static final String REFRESH_REVOCATION_REASON = "PASSWORD_RESET";

    private final PasswordResetTokenService tokenService;
    private final PasswordCredentialService credentialService;
    private final AppUserRepository appUserRepository;
    private final UserIdentityRepository identityRepository;
    private final CustomerRepository customerRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final CustomerBiometricDeviceService biometricDeviceService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public PasswordResetConfirmService(
            PasswordResetTokenService tokenService,
            PasswordCredentialService credentialService,
            AppUserRepository appUserRepository,
            UserIdentityRepository identityRepository,
            CustomerRepository customerRepository,
            RefreshTokenRepository refreshTokenRepository,
            CustomerBiometricDeviceService biometricDeviceService) {
        this(tokenService, credentialService, appUserRepository, identityRepository,
                customerRepository, refreshTokenRepository, biometricDeviceService, Clock.systemUTC());
    }

    PasswordResetConfirmService(
            PasswordResetTokenService tokenService,
            PasswordCredentialService credentialService,
            AppUserRepository appUserRepository,
            UserIdentityRepository identityRepository,
            CustomerRepository customerRepository,
            RefreshTokenRepository refreshTokenRepository,
            CustomerBiometricDeviceService biometricDeviceService,
            Clock clock) {
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService is required");
        this.credentialService = Objects.requireNonNull(credentialService, "credentialService is required");
        this.appUserRepository = Objects.requireNonNull(appUserRepository, "appUserRepository is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.refreshTokenRepository = Objects.requireNonNull(refreshTokenRepository, "refreshTokenRepository is required");
        this.biometricDeviceService = Objects.requireNonNull(
                biometricDeviceService, "biometricDeviceService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public PasswordResetConfirmResponse confirm(String email, String rawToken, String newPassword) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        UserIdentity resetIdentity = identityRepository
                .findByProviderAndEmailIgnoreCase(LoginProvider.LOCAL_PASSWORD, normalizedEmail)
                .orElseThrow(CustomerLoginException::emailNotRegistered);
        Instant confirmedAt = Instant.now(clock);
        PasswordResetToken consumed;
        try {
            consumed = tokenService.consume(rawToken, confirmedAt);
        } catch (PasswordResetException exception) {
            throw exception;
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw PasswordResetException.invalidOrExpired();
        }

        if (!consumed.getUserId().equals(resetIdentity.getUserId())) {
            throw PasswordResetException.invalidOrExpired();
        }

        boolean accountActive = appUserRepository.findById(consumed.getUserId())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE && !user.isDeleted())
                .isPresent();
        if (!accountActive) {
            throw PasswordResetException.invalidOrExpired();
        }

        credentialService.setPassword(consumed.getUserId(), newPassword, confirmedAt, false);
        List<UserIdentity> identities = identityRepository.findByUserId(consumed.getUserId());
        identities.stream()
                .filter(identity -> identity.getProvider() == LoginProvider.LOCAL_PASSWORD)
                .filter(identity -> !identity.isVerified())
                .forEach(UserIdentity::markVerified);
        identityRepository.saveAll(identities);
        customerRepository.findByAppUserIdAndDeletedAtIsNull(consumed.getUserId())
                .filter(customer -> customer.getStatus() == CustomerStatus.PENDING_VERIFICATION)
                .ifPresent(customer -> {
                    customer.activate();
                    customerRepository.save(customer);
                });
        List<RefreshToken> activeSessions =
                refreshTokenRepository.findByUserIdAndRevokedAtIsNull(consumed.getUserId());
        activeSessions.forEach(token -> token.revoke(confirmedAt, REFRESH_REVOCATION_REASON));
        refreshTokenRepository.saveAll(activeSessions);
        biometricDeviceService.revokeAllForUser(consumed.getUserId(), REFRESH_REVOCATION_REASON);
        return new PasswordResetConfirmResponse(true);
    }
}
