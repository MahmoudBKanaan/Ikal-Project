package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.PasswordResetRequestResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.PasswordCredentialRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Enumeration-safe password-reset request orchestration. */
@Service
public class PasswordResetRequestService {
    static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(30);

    private final UserIdentityRepository identityRepository;
    private final AppUserRepository userRepository;
    private final PasswordCredentialRepository credentialRepository;
    private final PasswordResetTokenService tokenService;
    private final PasswordResetTokenGenerator tokenGenerator;
    private final Optional<PasswordResetEmailSender> emailSender;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public PasswordResetRequestService(
            UserIdentityRepository identityRepository,
            AppUserRepository userRepository,
            PasswordCredentialRepository credentialRepository,
            PasswordResetTokenService tokenService,
            PasswordResetTokenGenerator tokenGenerator,
            Optional<PasswordResetEmailSender> emailSender) {
        this(identityRepository, userRepository, credentialRepository, tokenService,
                tokenGenerator, emailSender, Clock.systemUTC());
    }

    PasswordResetRequestService(
            UserIdentityRepository identityRepository,
            AppUserRepository userRepository,
            PasswordCredentialRepository credentialRepository,
            PasswordResetTokenService tokenService,
            PasswordResetTokenGenerator tokenGenerator,
            Optional<PasswordResetEmailSender> emailSender,
            Clock clock) {
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.credentialRepository = Objects.requireNonNull(credentialRepository, "credentialRepository is required");
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService is required");
        this.tokenGenerator = Objects.requireNonNull(tokenGenerator, "tokenGenerator is required");
        this.emailSender = Objects.requireNonNull(emailSender, "emailSender is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public PasswordResetRequestResponse request(String rawEmail, String ipAddress) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        Optional<UserIdentity> identity = identityRepository
                .findByProviderAndEmailIgnoreCaseAndVerifiedTrue(LoginProvider.LOCAL_PASSWORD, email);
        Optional<AppUser> user = identity.flatMap(value -> userRepository.findById(value.getUserId()));
        boolean eligible = user.isPresent()
                && user.get().getStatus() == UserStatus.ACTIVE
                && !user.get().isDeleted()
                && credentialRepository.existsById(user.get().getId())
                && emailSender.isPresent();
        if (!eligible) return PasswordResetRequestResponse.acceptedResponse();

        Instant issuedAt = Instant.now(clock);
        String rawToken = tokenGenerator.generate();
        tokenService.issue(
                user.get().getId(), rawToken, issuedAt, issuedAt.plus(RESET_TOKEN_TTL), ipAddress);
        emailSender.orElseThrow().sendPasswordReset(email, rawToken);
        return PasswordResetRequestResponse.acceptedResponse();
    }
}
