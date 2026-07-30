package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.EmailPasswordLoginRequest;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.PasswordCredentialRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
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
class CustomerLoginServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-13T12:00:00Z");

    @Mock private UserIdentityRepository identityRepository;
    @Mock private AppUserRepository userRepository;
    @Mock private PasswordCredentialRepository credentialRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private PasswordHashService passwordHashService;
    @Mock private LoginAttemptThrottle loginAttemptThrottle;
    @Mock private LoginFailureRiskService loginFailureRiskService;
    @Mock private UserIdentity identity;
    @Mock private AppUser user;
    @Mock private PasswordCredential credential;
    @Mock private Customer customer;

    private CustomerLoginService service;

    @BeforeEach
    void setUp() {
        service = new CustomerLoginService(
                identityRepository, userRepository, credentialRepository, customerRepository,
                passwordHashService, loginAttemptThrottle, loginFailureRiskService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void authenticatesOnlyActiveLinkedCustomerAndRecordsLogin() {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        arrangeAccount(userId, customerId, companyId, UserType.CUSTOMER, CustomerStatus.ACTIVE);
        when(passwordHashService.matches("correct password", "$2a$12$encoded")).thenReturn(true);

        CustomerLoginResponse response = service.login(
                new EmailPasswordLoginRequest(" CUSTOMER@Example.COM ", "correct password"));

        assertThat(response).isEqualTo(new CustomerLoginResponse(userId, customerId, companyId, false));
        verify(identityRepository).findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "customer@example.com");
        verify(user).recordLogin(NOW);
        verify(userRepository).save(user);
        verify(loginAttemptThrottle).recordSuccess("customer@example.com");
    }

    @Test
    void rejectsPendingBlockedAndInactiveCustomerProfiles() {
        for (CustomerStatus status : new CustomerStatus[] {
                CustomerStatus.PENDING_VERIFICATION, CustomerStatus.BLOCKED, CustomerStatus.INACTIVE}) {
            arrangeAccount(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UserType.CUSTOMER, status);
            assertThatThrownBy(() -> service.login(
                            new EmailPasswordLoginRequest("customer@example.com", "correct password")))
                    .isInstanceOf(BadCredentialsException.class)
                    .hasMessage("Authentication failed");
        }
        verify(user, never()).recordLogin(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsNonCustomerAccountOnCustomerEndpoint() {
        arrangeAccount(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UserType.INTERNAL, CustomerStatus.ACTIVE);

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("customer@example.com", "correct password")))
                .isInstanceOf(BadCredentialsException.class);

        verify(passwordHashService, never()).matches(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDisabledAppUserBeforeCheckingPassword() {
        UUID userId = UUID.randomUUID();
        arrangeAccount(userId, UUID.randomUUID(), UUID.randomUUID(), UserType.CUSTOMER, CustomerStatus.ACTIVE);
        when(user.getStatus()).thenReturn(UserStatus.DISABLED);

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("customer@example.com", "correct password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(passwordHashService, never()).matches(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(user, never()).recordLogin(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsCustomerProfileFromDifferentCompany() {
        UUID userId = UUID.randomUUID();
        arrangeAccount(userId, UUID.randomUUID(), UUID.randomUUID(), UserType.CUSTOMER, CustomerStatus.ACTIVE);
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("customer@example.com", "correct password")))
                .isInstanceOf(BadCredentialsException.class);

        verify(passwordHashService, never()).matches(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private void arrangeAccount(
            UUID userId,
            UUID customerId,
            UUID companyId,
            UserType userType,
            CustomerStatus customerStatus) {
        when(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "customer@example.com")).thenReturn(Optional.of(identity));
        when(identity.getUserId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        when(user.getUserType()).thenReturn(userType);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(false);
        when(credentialRepository.findById(userId)).thenReturn(Optional.of(credential));
        when(credential.getPasswordHash()).thenReturn("$2a$12$encoded");
        when(credential.isForceReset()).thenReturn(false);
        when(customerRepository.findByAppUserId(userId)).thenReturn(Optional.of(customer));
        when(customer.getId()).thenReturn(customerId);
        when(customer.getIkalCompanyId()).thenReturn(companyId);
        when(customer.getStatus()).thenReturn(customerStatus);
        when(customer.isDeleted()).thenReturn(false);
    }
}
