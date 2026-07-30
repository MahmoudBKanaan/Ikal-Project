package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.BadCredentialsException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SaudiMobileLoginServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T14:00:00Z");
    @Mock private PhoneOrderNumberNormalizationService phoneNormalizer;
    @Mock private OtpVerificationService otpService;
    @Mock private SmsOtpSender smsSender;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private AppUserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private SecureRandom secureRandom;
    @Mock private OtpVerification challenge;
    @Mock private UserIdentity identity;
    @Mock private AppUser user;
    @Mock private Customer customer;
    private SaudiMobileLoginService service;

    @BeforeEach
    void setUp() {
        service = new SaudiMobileLoginService(
                phoneNormalizer, otpService, Optional.of(smsSender), identityRepository,
                userRepository, customerRepository, secureRandom, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void requestsHashedLoginOtpForNormalizedSaudiNumberAndSendsRawValueOnlyToGateway() {
        UUID verificationId = UUID.randomUUID();
        when(phoneNormalizer.normalizePhone("٠٥٠ ٠٠٠ ٠٠٠٠")).thenReturn("966500000000");
        when(secureRandom.nextInt(1_000_000)).thenReturn(12345);
        when(otpService.issue("966500000000", "LOGIN", "012345", NOW.plusSeconds(300), "127.0.0.1"))
                .thenReturn(challenge);
        when(challenge.getId()).thenReturn(verificationId);
        when(challenge.getExpiresAt()).thenReturn(NOW.plusSeconds(300));

        SaudiMobileLoginChallengeResponse response = service.request("٠٥٠ ٠٠٠ ٠٠٠٠", "127.0.0.1");

        assertThat(response).isEqualTo(new SaudiMobileLoginChallengeResponse(
                verificationId, NOW.plusSeconds(300)));
        verify(smsSender).sendLoginOtp("966500000000", "012345");
    }

    @Test
    void failsSafelyWhenSmsProviderIsNotConfigured() {
        SaudiMobileLoginService withoutSender = new SaudiMobileLoginService(
                phoneNormalizer, otpService, Optional.empty(), identityRepository,
                userRepository, customerRepository, secureRandom, Clock.fixed(NOW, ZoneOffset.UTC));
        when(phoneNormalizer.normalizePhone("0500000000")).thenReturn("966500000000");

        assertThatThrownBy(() -> withoutSender.request("0500000000", null))
                .isInstanceOf(IntegrationException.class);
    }

    @Test
    void rejectsNonSaudiMobileNumber() {
        when(phoneNormalizer.normalizePhone("1234")).thenReturn("1234");
        assertThatThrownBy(() -> service.request("1234", null))
                .isInstanceOf(IllegalArgumentException.class);
        verify(otpService, org.mockito.Mockito.never()).issue(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
        verify(smsSender, org.mockito.Mockito.never()).sendLoginOtp(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void verifiesOtpAndLogsInActiveSaudiMobileCustomer() {
        UUID verificationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        arrangeChallenge(verificationId);
        when(otpService.verify(verificationId, "123456", NOW)).thenReturn(true);
        when(identityRepository.findByProviderAndProviderSubject(
                LoginProvider.SAUDI_MOBILE, "966500000000")).thenReturn(Optional.of(identity));
        when(identity.isVerified()).thenReturn(true);
        when(identity.getUserId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(customerRepository.findByAppUserId(userId)).thenReturn(Optional.of(customer));
        when(customer.getId()).thenReturn(customerId);
        when(customer.getIkalCompanyId()).thenReturn(companyId);
        when(customer.getStatus()).thenReturn(CustomerStatus.ACTIVE);

        CustomerLoginResponse response = service.verify(verificationId, "123456");

        assertThat(response).isEqualTo(new CustomerLoginResponse(userId, customerId, companyId, false));
        verify(user).recordLogin(NOW);
        verify(userRepository).save(user);
    }

    @Test
    void rejectsWrongOtpAndNonLoginPurposeUniformly() {
        UUID verificationId = UUID.randomUUID();
        arrangeChallenge(verificationId);
        when(otpService.verify(verificationId, "000000", NOW)).thenReturn(false);
        assertThatThrownBy(() -> service.verify(verificationId, "000000"))
                .isInstanceOf(BadCredentialsException.class);

        when(challenge.getPurpose()).thenReturn("REGISTER");
        assertThatThrownBy(() -> service.verify(verificationId, "123456"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsVerifiedOtpWhenLinkedAccountIsDisabled() {
        UUID verificationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        arrangeChallenge(verificationId);
        when(otpService.verify(verificationId, "123456", NOW)).thenReturn(true);
        when(identityRepository.findByProviderAndProviderSubject(
                LoginProvider.SAUDI_MOBILE, "966500000000")).thenReturn(Optional.of(identity));
        when(identity.isVerified()).thenReturn(true);
        when(identity.getUserId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);
        when(user.getStatus()).thenReturn(UserStatus.DISABLED);
        when(customerRepository.findByAppUserId(userId)).thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> service.verify(verificationId, "123456"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(user, org.mockito.Mockito.never()).recordLogin(org.mockito.ArgumentMatchers.any());
        verify(userRepository, org.mockito.Mockito.never()).save(user);
    }

    private void arrangeChallenge(UUID verificationId) {
        when(otpService.get(verificationId)).thenReturn(challenge);
        when(challenge.getPurpose()).thenReturn("LOGIN");
        when(challenge.getPhone()).thenReturn("966500000000");
    }
}
