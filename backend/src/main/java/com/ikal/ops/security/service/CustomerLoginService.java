package com.ikal.ops.security.service;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.CustomerPasswordLoginRequest;
import com.ikal.ops.security.exception.CustomerLoginException;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.PasswordCredentialRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.mapper.AuthMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.security.authentication.BadCredentialsException;
import com.ikal.ops.common.exception.RateLimitException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Authenticates only active customer accounts with a verified local identity and customer profile. */
@Service
public class CustomerLoginService {

    private static final String AUTHENTICATION_FAILED = "Authentication failed";

    private final UserIdentityRepository identityRepository;
    private final PhoneOrderNumberNormalizationService phoneNormalizer;
    private final AppUserRepository userRepository;
    private final PasswordCredentialRepository credentialRepository;
    private final CustomerRepository customerRepository;
    private final PasswordHashService passwordHashService;
    private final LoginAttemptThrottle loginAttemptThrottle;
    private final LoginFailureRiskService loginFailureRiskService;
    private final LocalMobileSessionService localMobileSessionService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public CustomerLoginService(
            UserIdentityRepository identityRepository,
            PhoneOrderNumberNormalizationService phoneNormalizer,
            AppUserRepository userRepository,
            PasswordCredentialRepository credentialRepository,
            CustomerRepository customerRepository,
            PasswordHashService passwordHashService,
            LoginAttemptThrottle loginAttemptThrottle,
            LoginFailureRiskService loginFailureRiskService,
            LocalMobileSessionService localMobileSessionService) {
        this(identityRepository, phoneNormalizer, userRepository, credentialRepository, customerRepository,
                passwordHashService, loginAttemptThrottle, loginFailureRiskService,
                localMobileSessionService, Clock.systemUTC());
    }

    CustomerLoginService(
            UserIdentityRepository identityRepository,
            PhoneOrderNumberNormalizationService phoneNormalizer,
            AppUserRepository userRepository,
            PasswordCredentialRepository credentialRepository,
            CustomerRepository customerRepository,
            PasswordHashService passwordHashService,
            LoginAttemptThrottle loginAttemptThrottle,
            LoginFailureRiskService loginFailureRiskService,
            LocalMobileSessionService localMobileSessionService,
            Clock clock) {
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.phoneNormalizer = Objects.requireNonNull(phoneNormalizer, "phoneNormalizer is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.credentialRepository = Objects.requireNonNull(credentialRepository, "credentialRepository is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.passwordHashService = Objects.requireNonNull(passwordHashService, "passwordHashService is required");
        this.loginAttemptThrottle = Objects.requireNonNull(loginAttemptThrottle, "loginAttemptThrottle is required");
        this.loginFailureRiskService = Objects.requireNonNull(loginFailureRiskService, "loginFailureRiskService is required");
        this.localMobileSessionService = Objects.requireNonNull(
                localMobileSessionService, "localMobileSessionService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional(noRollbackFor = {BadCredentialsException.class, RateLimitException.class})
    public CustomerLoginResponse login(CustomerPasswordLoginRequest request) {
        Objects.requireNonNull(request, "request is required");
        String identifier = normalizeIdentifier(request.identifier());
        loginAttemptThrottle.assertAllowed(identifier);
        String normalizedPhone = phoneNormalizer.normalizePhone(identifier);
        String canonicalPhone = normalizedPhone != null && normalizedPhone.matches("^9665[0-9]{8}$")
                ? "+" + normalizedPhone
                : null;
        boolean emailIdentifier = looksLikeEmail(identifier);
        String normalizedName = !emailIdentifier && canonicalPhone == null
                ? ArabicSearchNormalizer.normalizeForSearch(identifier)
                : null;
        List<AppUser> candidates = userRepository.findCustomerLoginCandidates(
                identifier, canonicalPhone, normalizedName);
        if (candidates.isEmpty()) {
            loginAttemptThrottle.recordFailure(identifier);
            if (canonicalPhone != null) throw CustomerLoginException.mobileNotRegistered();
            if (emailIdentifier) throw CustomerLoginException.emailNotRegistered();
            throw CustomerLoginException.usernameNotRegistered();
        }
        Optional<AppUser> user = candidates.size() == 1
                ? Optional.of(candidates.get(0))
                : Optional.empty();
        boolean verifiedLocalIdentity = user
                .map(value -> identityRepository.existsByUserIdAndProviderAndVerifiedTrue(
                        value.getId(), LoginProvider.LOCAL_PASSWORD))
                .orElse(false);
        Optional<PasswordCredential> credential = user.flatMap(value -> credentialRepository.findById(value.getId()));
        Optional<Customer> customer = user.flatMap(value -> customerRepository.findByAppUserId(value.getId()));
        Instant loginAt = Instant.now(clock);

        if (user.isPresent() && user.get().isLoginLockedAt(loginAt)) throw RateLimitException.login();

        if (user.isEmpty()
                || !verifiedLocalIdentity
                || credential.isEmpty()
                || customer.isEmpty()
                || user.get().getUserType() != UserType.CUSTOMER
                || user.get().getStatus() != UserStatus.ACTIVE
                || user.get().isDeleted()
                || customer.get().getStatus() != CustomerStatus.ACTIVE
                || customer.get().isDeleted()
                || !user.get().getIkalCompanyId().equals(customer.get().getIkalCompanyId())) {
            user.ifPresent(value -> loginFailureRiskService.recordFailure(value, loginAt));
            loginAttemptThrottle.recordFailure(identifier);
            throw new BadCredentialsException(AUTHENTICATION_FAILED);
        }

        if (!passwordHashService.matches(request.password(), credential.get().getPasswordHash())) {
            loginFailureRiskService.recordFailure(user.get(), loginAt);
            loginAttemptThrottle.recordFailure(identifier);
            throw CustomerLoginException.wrongPassword();
        }

        AppUser authenticatedUser = user.get();
        authenticatedUser.recordLogin(loginAt);
        userRepository.save(authenticatedUser);
        loginAttemptThrottle.recordSuccess(identifier);
        CustomerLoginResponse login = AuthMapper.INSTANCE.toCustomerLoginResponse(
                authenticatedUser, customer.get(), credential.get().isForceReset());
        if (login.passwordResetRequired()) return login;
        return localMobileSessionService.issue(authenticatedUser.getId())
                .map(session -> new CustomerLoginResponse(
                        login.userId(),
                        login.customerId(),
                        login.ikalCompanyId(),
                        false,
                        session.accessToken(),
                        session.refreshToken(),
                        session.tokenType(),
                        session.accessTokenExpiresAt(),
                        session.refreshTokenExpiresAt()))
                .orElse(login);
    }

    private static String normalizeIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadCredentialsException(AUTHENTICATION_FAILED);
        }
        return identifier.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean looksLikeEmail(String identifier) {
        return identifier.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }
}
