package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.EmailPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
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
import com.ikal.ops.common.exception.RateLimitException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailPasswordLoginServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-13T10:00:00Z");

    @Mock private UserIdentityRepository identityRepository;
    @Mock private AppUserRepository userRepository;
    @Mock private PasswordCredentialRepository credentialRepository;
    @Mock private PasswordHashService passwordHashService;
    @Mock private PrivilegedMfaPolicy privilegedMfaPolicy;
    @Mock private LoginAttemptThrottle loginAttemptThrottle;
    @Mock private LoginFailureRiskService loginFailureRiskService;
    @Mock private UserIdentity identity;
    @Mock private AppUser user;
    @Mock private PasswordCredential credential;

    private EmailPasswordLoginService service;

    @BeforeEach
    void setUp() {
        service = new EmailPasswordLoginService(
                identityRepository,
                userRepository,
                credentialRepository,
                passwordHashService,
                privilegedMfaPolicy,
                loginAttemptThrottle,
                loginFailureRiskService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void authenticatesVerifiedLocalIdentityAndRecordsLogin() {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        arrangeAccount(userId, companyId, UserStatus.ACTIVE, true, true);
        when(passwordHashService.matches("correct password", "$2a$12$encoded")).thenReturn(true);

        EmailPasswordLoginResponse response = service.login(
                new EmailPasswordLoginRequest("  USER@Example.COM ", "correct password"));

        assertThat(response).isEqualTo(new EmailPasswordLoginResponse(
                userId, companyId, UserType.INTERNAL, true, true));
        verify(identityRepository).findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "user@example.com");
        verify(user).recordLogin(NOW);
        verify(userRepository).save(user);
        verify(loginAttemptThrottle).recordSuccess("user@example.com");
    }

    @Test
    void rejectsUnknownEmailWithoutLookingUpCredential() {
        when(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("missing@example.com", "some password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialRepository, never()).findById(org.mockito.ArgumentMatchers.any());
        verify(loginAttemptThrottle).recordFailure("missing@example.com");
    }

    @Test
    void requiresMfaForPrivilegedInternalUserEvenWhenAccountFlagIsFalse() {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        arrangeAccount(userId, companyId, UserStatus.ACTIVE, false, false);
        when(passwordHashService.matches("correct password", "$2a$12$encoded")).thenReturn(true);
        when(privilegedMfaPolicy.requiresMfa(userId, UserType.INTERNAL)).thenReturn(true);

        EmailPasswordLoginResponse response = service.login(
                new EmailPasswordLoginRequest("user@example.com", "correct password"));

        assertThat(response.mfaRequired()).isTrue();
        verify(privilegedMfaPolicy).requiresMfa(userId, UserType.INTERNAL);
    }

    @Test
    void rejectsWrongPasswordWithoutRecordingLogin() {
        UUID userId = UUID.randomUUID();
        arrangeAccount(userId, UUID.randomUUID(), UserStatus.ACTIVE, false, false);
        when(passwordHashService.matches("wrong password", "$2a$12$encoded")).thenReturn(false);

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("user@example.com", "wrong password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(user, never()).recordLogin(org.mockito.ArgumentMatchers.any());
        verify(userRepository, never()).save(user);
        verify(loginAttemptThrottle).recordFailure("user@example.com");
        verify(loginFailureRiskService).recordFailure(user, NOW);
    }

    @Test
    void rejectsTemporarilyLockedAccountBeforePasswordComparison() {
        UUID userId = UUID.randomUUID();
        arrangeAccount(userId, UUID.randomUUID(), UserStatus.ACTIVE, false, false);
        when(user.isLoginLockedAt(NOW)).thenReturn(true);

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("user@example.com", "correct password")))
                .isInstanceOf(RateLimitException.class);

        verify(passwordHashService, never()).matches(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(user, never()).recordLogin(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDisabledAccountEvenWhenPasswordWouldMatch() {
        arrangeAccount(UUID.randomUUID(), UUID.randomUUID(), UserStatus.DISABLED, false, false);

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("user@example.com", "correct password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(passwordHashService, never()).matches(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsSoftDeletedAccountBeforePasswordComparison() {
        UUID userId = UUID.randomUUID();
        arrangeAccount(userId, UUID.randomUUID(), UserStatus.ACTIVE, false, false);
        when(user.isDeleted()).thenReturn(true);

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("user@example.com", "correct password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(passwordHashService, never()).matches(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(user, never()).recordLogin(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void keepsCustomerAuthenticationOnDedicatedCustomerFlow() {
        UUID userId = UUID.randomUUID();
        arrangeAccount(userId, UUID.randomUUID(), UserStatus.ACTIVE, false, false);
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);

        assertThatThrownBy(() -> service.login(
                        new EmailPasswordLoginRequest("user@example.com", "correct password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(passwordHashService, never()).matches(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private void arrangeAccount(
            UUID userId, UUID companyId, UserStatus status, boolean mfaEnabled, boolean forceReset) {
        when(identity.getUserId()).thenReturn(userId);
        when(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "user@example.com")).thenReturn(Optional.of(identity));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(user.getStatus()).thenReturn(status);
        when(user.isDeleted()).thenReturn(false);
        when(user.isMfaEnabled()).thenReturn(mfaEnabled);
        when(credentialRepository.findById(userId)).thenReturn(Optional.of(credential));
        when(credential.getPasswordHash()).thenReturn("$2a$12$encoded");
        when(credential.isForceReset()).thenReturn(forceReset);
    }
}
