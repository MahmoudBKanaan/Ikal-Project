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
class WhatsAppOtpLoginServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T15:00:00Z");
    @Mock private PhoneOrderNumberNormalizationService phoneNormalizer;
    @Mock private OtpVerificationService otpService;
    @Mock private WhatsAppOtpSender sender;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private AppUserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private SecureRandom secureRandom;
    @Mock private OtpVerification challenge;
    @Mock private UserIdentity identity;
    @Mock private AppUser user;
    @Mock private Customer customer;
    private WhatsAppOtpLoginService service;

    @BeforeEach
    void setUp() {
        service = new WhatsAppOtpLoginService(
                phoneNormalizer, otpService, Optional.of(sender), identityRepository,
                userRepository, customerRepository, secureRandom, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void sendsSixDigitLoginOtpThroughWhatsAppGateway() {
        when(phoneNormalizer.normalizePhone("0500000000")).thenReturn("966500000000");
        when(secureRandom.nextInt(1_000_000)).thenReturn(7);
        when(otpService.issue("966500000000", "LOGIN", "000007", NOW.plusSeconds(300), "127.0.0.1"))
                .thenReturn(challenge);
        when(challenge.getExpiresAt()).thenReturn(NOW.plusSeconds(300));

        service.request("0500000000", "127.0.0.1");

        verify(sender).sendLoginOtp("966500000000", "000007");
    }

    @Test
    void failsSafelyWithoutWhatsAppProvider() {
        WhatsAppOtpLoginService noProvider = new WhatsAppOtpLoginService(
                phoneNormalizer, otpService, Optional.empty(), identityRepository,
                userRepository, customerRepository, secureRandom, Clock.fixed(NOW, ZoneOffset.UTC));
        when(phoneNormalizer.normalizePhone("0500000000")).thenReturn("966500000000");

        assertThatThrownBy(() -> noProvider.request("0500000000", null))
                .isInstanceOf(IntegrationException.class);
    }

    @Test
    void verifiesOtpAgainstWhatsAppIdentityAndActiveCustomer() {
        UUID verificationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(otpService.get(verificationId)).thenReturn(challenge);
        when(challenge.getPurpose()).thenReturn("LOGIN");
        when(challenge.getPhone()).thenReturn("966500000000");
        when(otpService.verify(verificationId, "123456", NOW)).thenReturn(true);
        when(identityRepository.findByProviderAndProviderSubject(
                LoginProvider.WHATSAPP_OTP, "966500000000")).thenReturn(Optional.of(identity));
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

        assertThat(service.verify(verificationId, "123456"))
                .isEqualTo(new CustomerLoginResponse(userId, customerId, companyId, false));
        verify(user).recordLogin(NOW);
        verify(userRepository).save(user);
    }

    @Test
    void rejectsOtpWhenNoVerifiedWhatsAppIdentityExists() {
        UUID verificationId = UUID.randomUUID();
        when(otpService.get(verificationId)).thenReturn(challenge);
        when(challenge.getPurpose()).thenReturn("LOGIN");
        when(challenge.getPhone()).thenReturn("966500000000");
        when(otpService.verify(verificationId, "123456", NOW)).thenReturn(true);
        when(identityRepository.findByProviderAndProviderSubject(
                LoginProvider.WHATSAPP_OTP, "966500000000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify(verificationId, "123456"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");
    }
}
