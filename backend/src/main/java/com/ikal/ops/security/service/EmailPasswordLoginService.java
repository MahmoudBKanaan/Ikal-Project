package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.EmailPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.PasswordCredentialRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.mapper.AuthMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import com.ikal.ops.common.exception.RateLimitException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Authenticates an SKB v3 LOCAL_PASSWORD identity without exposing credential details. */
@Service
public class EmailPasswordLoginService {

    private static final String AUTHENTICATION_FAILED = "Authentication failed";

    private final UserIdentityRepository identityRepository;
    private final AppUserRepository userRepository;
    private final PasswordCredentialRepository credentialRepository;
    private final PasswordHashService passwordHashService;
    private final PrivilegedMfaPolicy privilegedMfaPolicy;
    private final LoginAttemptThrottle loginAttemptThrottle;
    private final LoginFailureRiskService loginFailureRiskService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public EmailPasswordLoginService(
            UserIdentityRepository identityRepository,
            AppUserRepository userRepository,
            PasswordCredentialRepository credentialRepository,
            PasswordHashService passwordHashService,
            PrivilegedMfaPolicy privilegedMfaPolicy,
            LoginAttemptThrottle loginAttemptThrottle,
            LoginFailureRiskService loginFailureRiskService) {
        this(identityRepository, userRepository, credentialRepository, passwordHashService,
                privilegedMfaPolicy, loginAttemptThrottle, loginFailureRiskService, Clock.systemUTC());
    }

    EmailPasswordLoginService(
            UserIdentityRepository identityRepository,
            AppUserRepository userRepository,
            PasswordCredentialRepository credentialRepository,
            PasswordHashService passwordHashService,
            PrivilegedMfaPolicy privilegedMfaPolicy,
            LoginAttemptThrottle loginAttemptThrottle,
            LoginFailureRiskService loginFailureRiskService,
            Clock clock) {
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.credentialRepository = Objects.requireNonNull(credentialRepository, "credentialRepository is required");
        this.passwordHashService = Objects.requireNonNull(passwordHashService, "passwordHashService is required");
        this.privilegedMfaPolicy = Objects.requireNonNull(privilegedMfaPolicy, "privilegedMfaPolicy is required");
        this.loginAttemptThrottle = Objects.requireNonNull(loginAttemptThrottle, "loginAttemptThrottle is required");
        this.loginFailureRiskService = Objects.requireNonNull(loginFailureRiskService, "loginFailureRiskService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional(noRollbackFor = {BadCredentialsException.class, RateLimitException.class})
    public EmailPasswordLoginResponse login(EmailPasswordLoginRequest request) {
        Objects.requireNonNull(request, "request is required");
        String email = normalizeEmail(request.email());
        loginAttemptThrottle.assertAllowed(email);

        Optional<UserIdentity> identity = identityRepository
                .findByProviderAndEmailIgnoreCaseAndVerifiedTrue(LoginProvider.LOCAL_PASSWORD, email);
        Optional<AppUser> user = identity.flatMap(value -> userRepository.findById(value.getUserId()));
        Optional<PasswordCredential> credential = user.flatMap(value -> credentialRepository.findById(value.getId()));
        Instant loginAt = Instant.now(clock);

        if (user.isPresent() && user.get().isLoginLockedAt(loginAt)) throw RateLimitException.login();

        if (identity.isEmpty()
                || user.isEmpty()
                || credential.isEmpty()
                || user.get().getUserType() == com.ikal.ops.security.domain.UserType.CUSTOMER
                || user.get().getStatus() != UserStatus.ACTIVE
                || user.get().isDeleted()
                || !passwordHashService.matches(request.password(), credential.get().getPasswordHash())) {
            user.ifPresent(value -> loginFailureRiskService.recordFailure(value, loginAt));
            loginAttemptThrottle.recordFailure(email);
            throw new BadCredentialsException(AUTHENTICATION_FAILED);
        }

        AppUser authenticatedUser = user.get();
        authenticatedUser.recordLogin(loginAt);
        userRepository.save(authenticatedUser);
        loginAttemptThrottle.recordSuccess(email);

        boolean mfaRequired = authenticatedUser.isMfaEnabled()
                || privilegedMfaPolicy.requiresMfa(
                        authenticatedUser.getId(), authenticatedUser.getUserType());
        return AuthMapper.INSTANCE.toLoginResponse(authenticatedUser, credential.get(), mfaRequired);
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new BadCredentialsException(AUTHENTICATION_FAILED);
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
