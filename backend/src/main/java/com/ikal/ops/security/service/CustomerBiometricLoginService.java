package com.ikal.ops.security.service;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.BiometricChallenge;
import com.ikal.ops.security.domain.BiometricDevice;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.BiometricChallengeRequest;
import com.ikal.ops.security.dto.BiometricChallengeResponse;
import com.ikal.ops.security.dto.BiometricLoginRequest;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.mapper.AuthMapper;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.BiometricChallengeRepository;
import com.ikal.ops.security.repository.BiometricDeviceRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Issues a one-time challenge and a customer session after device-secret verification. */
@Service
public class CustomerBiometricLoginService {

    static final Duration CHALLENGE_TTL = Duration.ofMinutes(2);
    private static final String AUTHENTICATION_FAILED = "Authentication failed";

    private final BiometricDeviceRepository deviceRepository;
    private final BiometricChallengeRepository challengeRepository;
    private final AppUserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordHashService passwordHashService;
    private final LocalMobileSessionService localMobileSessionService;
    private final LoginAttemptThrottle loginAttemptThrottle;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public CustomerBiometricLoginService(
            BiometricDeviceRepository deviceRepository,
            BiometricChallengeRepository challengeRepository,
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            PasswordHashService passwordHashService,
            LocalMobileSessionService localMobileSessionService,
            LoginAttemptThrottle loginAttemptThrottle) {
        this(deviceRepository, challengeRepository, userRepository, customerRepository,
                passwordHashService, localMobileSessionService, loginAttemptThrottle, Clock.systemUTC());
    }

    CustomerBiometricLoginService(
            BiometricDeviceRepository deviceRepository,
            BiometricChallengeRepository challengeRepository,
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            PasswordHashService passwordHashService,
            LocalMobileSessionService localMobileSessionService,
            LoginAttemptThrottle loginAttemptThrottle,
            Clock clock) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository is required");
        this.challengeRepository = Objects.requireNonNull(challengeRepository, "challengeRepository is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.passwordHashService = Objects.requireNonNull(passwordHashService, "passwordHashService is required");
        this.localMobileSessionService = Objects.requireNonNull(
                localMobileSessionService, "localMobileSessionService is required");
        this.loginAttemptThrottle = Objects.requireNonNull(loginAttemptThrottle, "loginAttemptThrottle is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public BiometricChallengeResponse challenge(BiometricChallengeRequest request) {
        Objects.requireNonNull(request, "request is required");
        String throttleKey = "biometric:" + request.deviceId();
        loginAttemptThrottle.assertAllowed(throttleKey);
        BiometricDevice device = deviceRepository
                .findByDeviceIdAndRevokedAtIsNull(request.deviceId())
                .orElseThrow(() -> new BadCredentialsException(AUTHENTICATION_FAILED));
        Instant now = Instant.now(clock);
        if (!device.isActiveAt(now)) {
            throw new BadCredentialsException(AUTHENTICATION_FAILED);
        }
        BiometricChallenge challenge = new BiometricChallenge(device.getId(), now, now.plus(CHALLENGE_TTL));
        challengeRepository.save(challenge);
        return new BiometricChallengeResponse(challenge.getId(), challenge.getExpiresAt());
    }

    @Transactional
    public CustomerLoginResponse login(BiometricLoginRequest request) {
        Objects.requireNonNull(request, "request is required");
        String throttleKey = "biometric:" + request.deviceId();
        loginAttemptThrottle.assertAllowed(throttleKey);
        Instant now = Instant.now(clock);
        BiometricDevice device = deviceRepository
                .findByDeviceIdAndRevokedAtIsNull(request.deviceId())
                .orElseGet(() -> fail(throttleKey));
        BiometricChallenge challenge = challengeRepository
                .findById(request.challengeId())
                .orElseGet(() -> fail(throttleKey));
        if (!challenge.getDeviceId().equals(device.getId()) || !challenge.isUsableAt(now)) {
            return fail(throttleKey);
        }
        if (!passwordHashService.matches(request.secret(), device.getCredentialHash())) {
            return fail(throttleKey);
        }
        AppUser user = userRepository.findById(device.getUserId()).orElseGet(() -> fail(throttleKey));
        Optional<Customer> customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.getId());
        if (user.getUserType() != UserType.CUSTOMER
                || user.getStatus() != UserStatus.ACTIVE
                || user.isDeleted()
                || customer.isEmpty()
                || customer.get().getStatus() != CustomerStatus.ACTIVE) {
            return fail(throttleKey);
        }
        challenge.consume(now);
        challengeRepository.save(challenge);
        device.markUsed(now);
        deviceRepository.save(device);
        user.recordLogin(now);
        userRepository.save(user);
        loginAttemptThrottle.recordSuccess(throttleKey);
        CustomerLoginResponse login = AuthMapper.INSTANCE.toCustomerLoginResponse(user, customer.get(), false);
        return localMobileSessionService.issue(user.getId())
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

    private <T> T fail(String throttleKey) {
        loginAttemptThrottle.recordFailure(throttleKey);
        throw new BadCredentialsException(AUTHENTICATION_FAILED);
    }
}
