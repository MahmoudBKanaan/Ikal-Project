package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.OtpVerification;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.SaudiMobileLoginChallengeResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.mapper.AuthMapper;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

/** WhatsApp OTP login for verified, active customer identities. */
@Service
public class WhatsAppOtpLoginService {
    static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final Pattern SAUDI_MOBILE = Pattern.compile("^9665[0-9]{8}$");
    private static final String PURPOSE = "LOGIN";
    private static final String AUTHENTICATION_FAILED = "Authentication failed";

    private final PhoneOrderNumberNormalizationService phoneNormalizer;
    private final OtpVerificationService otpService;
    private final Optional<WhatsAppOtpSender> sender;
    private final UserIdentityRepository identityRepository;
    private final AppUserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final SecureRandom secureRandom;
    private final Clock clock;
    private final Optional<LocalMobileSessionService> localMobileSessionService;
    private final boolean discloseOtpLocally;

    @org.springframework.beans.factory.annotation.Autowired
    public WhatsAppOtpLoginService(
            PhoneOrderNumberNormalizationService phoneNormalizer,
            OtpVerificationService otpService,
            Optional<WhatsAppOtpSender> sender,
            UserIdentityRepository identityRepository,
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            Optional<LocalMobileSessionService> localMobileSessionService,
            @Value("${ikal.auth.local-otp.disclose-code-locally:false}") boolean discloseOtpLocally) {
        this(phoneNormalizer, otpService, sender, identityRepository, userRepository,
                customerRepository, localMobileSessionService, discloseOtpLocally,
                new SecureRandom(), Clock.systemUTC());
    }

    WhatsAppOtpLoginService(
            PhoneOrderNumberNormalizationService phoneNormalizer,
            OtpVerificationService otpService,
            Optional<WhatsAppOtpSender> sender,
            UserIdentityRepository identityRepository,
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            SecureRandom secureRandom,
            Clock clock) {
        this(phoneNormalizer, otpService, sender, identityRepository, userRepository,
                customerRepository, Optional.empty(), false, secureRandom, clock);
    }

    WhatsAppOtpLoginService(
            PhoneOrderNumberNormalizationService phoneNormalizer,
            OtpVerificationService otpService,
            Optional<WhatsAppOtpSender> sender,
            UserIdentityRepository identityRepository,
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            Optional<LocalMobileSessionService> localMobileSessionService,
            boolean discloseOtpLocally,
            SecureRandom secureRandom,
            Clock clock) {
        this.phoneNormalizer = Objects.requireNonNull(phoneNormalizer, "phoneNormalizer is required");
        this.otpService = Objects.requireNonNull(otpService, "otpService is required");
        this.sender = Objects.requireNonNull(sender, "sender is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.localMobileSessionService = Objects.requireNonNull(
                localMobileSessionService, "localMobileSessionService is required");
        this.discloseOtpLocally = discloseOtpLocally;
        this.secureRandom = Objects.requireNonNull(secureRandom, "secureRandom is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public SaudiMobileLoginChallengeResponse request(String rawPhone, String ipAddress) {
        String phone = requireSaudiMobile(rawPhone);
        if (sender.isEmpty() && !discloseOtpLocally) throw IntegrationException.providerUnavailable();
        String rawOtp = "%06d".formatted(secureRandom.nextInt(1_000_000));
        Instant expiresAt = Instant.now(clock).plus(OTP_TTL);
        OtpVerification challenge = otpService.issue(phone, PURPOSE, rawOtp, expiresAt, ipAddress);
        sender.ifPresent(delivery -> delivery.sendLoginOtp(phone, rawOtp));
        SaudiMobileLoginChallengeResponse response = AuthMapper.INSTANCE.toOtpChallengeResponse(challenge);
        return discloseOtpLocally
                ? new SaudiMobileLoginChallengeResponse(
                        response.verificationId(), response.expiresAt(), rawOtp)
                : response;
    }

    @Transactional
    public CustomerLoginResponse verify(UUID verificationId, String rawOtp) {
        OtpVerification challenge;
        try {
            challenge = otpService.get(verificationId);
        } catch (IllegalArgumentException exception) {
            throw failure();
        }
        if (!PURPOSE.equals(challenge.getPurpose()) || !SAUDI_MOBILE.matcher(challenge.getPhone()).matches()) {
            throw failure();
        }
        if (!otpService.verify(verificationId, rawOtp, Instant.now(clock))) throw failure();

        Optional<UserIdentity> identity = identityRepository.findByProviderAndProviderSubject(
                LoginProvider.WHATSAPP_OTP, challenge.getPhone());
        Optional<AppUser> user = identity.flatMap(value -> userRepository.findById(value.getUserId()));
        Optional<Customer> customer = user.flatMap(value -> customerRepository.findByAppUserId(value.getId()));
        if (identity.isEmpty() || !identity.get().isVerified() || user.isEmpty() || customer.isEmpty()
                || user.get().getUserType() != UserType.CUSTOMER
                || user.get().getStatus() != UserStatus.ACTIVE || user.get().isDeleted()
                || customer.get().getStatus() != CustomerStatus.ACTIVE || customer.get().isDeleted()
                || !user.get().getIkalCompanyId().equals(customer.get().getIkalCompanyId())) {
            throw failure();
        }
        AppUser authenticated = user.get();
        authenticated.recordLogin(Instant.now(clock));
        userRepository.save(authenticated);
        CustomerLoginResponse login = AuthMapper.INSTANCE.toCustomerLoginResponse(
                authenticated, customer.get(), false);
        return localMobileSessionService.flatMap(service -> service.issue(authenticated.getId()))
                .map(session -> new CustomerLoginResponse(
                        login.userId(), login.customerId(), login.ikalCompanyId(), false,
                        session.accessToken(), session.refreshToken(), session.tokenType(),
                        session.accessTokenExpiresAt(), session.refreshTokenExpiresAt()))
                .orElse(login);
    }

    private String requireSaudiMobile(String rawPhone) {
        String normalized = phoneNormalizer.normalizePhone(rawPhone);
        if (normalized == null || !SAUDI_MOBILE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("A valid Saudi mobile number is required");
        }
        return normalized;
    }

    private static BadCredentialsException failure() {
        return new BadCredentialsException(AUTHENTICATION_FAILED);
    }
}
