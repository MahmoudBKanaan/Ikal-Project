package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.BiometricChallenge;
import com.ikal.ops.security.domain.BiometricDevice;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.BiometricChallengeRequest;
import com.ikal.ops.security.dto.BiometricLoginRequest;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.BiometricChallengeRepository;
import com.ikal.ops.security.repository.BiometricDeviceRepository;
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
import org.springframework.security.authentication.BadCredentialsException;

@ExtendWith(MockitoExtension.class)
class CustomerBiometricLoginServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-15T12:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID CUSTOMER_ID = UUID.randomUUID();
    private static final UUID COMPANY_ID = UUID.randomUUID();
    private static final UUID DEVICE_ID = UUID.randomUUID();

    @Mock private BiometricDeviceRepository deviceRepository;
    @Mock private BiometricChallengeRepository challengeRepository;
    @Mock private AppUserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private PasswordHashService passwordHashService;
    @Mock private LocalMobileSessionService localMobileSessionService;
    @Mock private LoginAttemptThrottle loginAttemptThrottle;
    @Mock private AppUser user;
    @Mock private Customer customer;

    private CustomerBiometricLoginService service;

    @BeforeEach
    void setUp() {
        service = new CustomerBiometricLoginService(
                deviceRepository, challengeRepository, userRepository, customerRepository,
                passwordHashService, localMobileSessionService, loginAttemptThrottle,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void issuesAChallengeOnlyForAnActiveRegisteredDevice() {
        BiometricDevice device = new BiometricDevice(
                USER_ID, DEVICE_ID, "$2a$12$hashed", "ANDROID", "Pixel", NOW.minusSeconds(60));
        when(deviceRepository.findByDeviceIdAndRevokedAtIsNull(DEVICE_ID)).thenReturn(Optional.of(device));
        when(challengeRepository.save(org.mockito.ArgumentMatchers.any(BiometricChallenge.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.challenge(new BiometricChallengeRequest(DEVICE_ID));

        assertThat(response.challengeId()).isNotNull();
        assertThat(response.expiresAt()).isEqualTo(NOW.plus(CustomerBiometricLoginService.CHALLENGE_TTL));
    }

    @Test
    void rejectsUnknownDevicesWithoutDisclosingExistence() {
        when(deviceRepository.findByDeviceIdAndRevokedAtIsNull(DEVICE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.challenge(new BiometricChallengeRequest(DEVICE_ID)))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void logsInWithAValidChallengeAndDeviceSecret() {
        BiometricDevice device = new BiometricDevice(
                USER_ID, DEVICE_ID, "$2a$12$hashed", "ANDROID", "Pixel", NOW.minusSeconds(60));
        BiometricChallenge challenge = new BiometricChallenge(device.getId(), NOW, NOW.plusSeconds(120));
        when(deviceRepository.findByDeviceIdAndRevokedAtIsNull(DEVICE_ID)).thenReturn(Optional.of(device));
        when(challengeRepository.findById(challenge.getId())).thenReturn(Optional.of(challenge));
        when(passwordHashService.matches("device-secret-value-32-chars-min", "$2a$12$hashed")).thenReturn(true);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(USER_ID);
        when(user.getIkalCompanyId()).thenReturn(COMPANY_ID);
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(false);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(USER_ID)).thenReturn(Optional.of(customer));
        when(customer.getId()).thenReturn(CUSTOMER_ID);
        when(customer.getStatus()).thenReturn(CustomerStatus.ACTIVE);
        when(localMobileSessionService.issue(USER_ID)).thenReturn(Optional.of(
                new LocalMobileSessionService.LocalMobileSession(
                        "access", "refresh", "Local", NOW.plusSeconds(300), NOW.plusSeconds(3600))));

        CustomerLoginResponse response = service.login(new BiometricLoginRequest(
                DEVICE_ID, challenge.getId(), "device-secret-value-32-chars-min"));

        assertThat(response.userId()).isEqualTo(USER_ID);
        assertThat(response.customerId()).isEqualTo(CUSTOMER_ID);
        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.refreshToken()).isEqualTo("refresh");
    }
}
