package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.exception.CustomerLoginException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;

@ExtendWith(MockitoExtension.class)
class PasswordResetConfirmServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T17:00:00Z");
    private static final String EMAIL = "customer@example.test";
    @Mock private PasswordResetTokenService tokenService;
    @Mock private PasswordCredentialService credentialService;
    @Mock private AppUserRepository appUserRepository;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private CustomerBiometricDeviceService biometricDeviceService;
    @Mock private PasswordResetToken resetToken;
    @Mock private RefreshToken firstSession;
    @Mock private RefreshToken secondSession;
    @Mock private AppUser user;
    @Mock private UserIdentity identity;
    @Mock private Customer customer;
    private PasswordResetConfirmService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetConfirmService(
                tokenService, credentialService, appUserRepository, identityRepository,
                customerRepository, refreshTokenRepository, biometricDeviceService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        org.mockito.Mockito.lenient().when(identityRepository.findByProviderAndEmailIgnoreCase(
                LoginProvider.LOCAL_PASSWORD, EMAIL)).thenReturn(Optional.of(identity));
        org.mockito.Mockito.lenient().when(identity.getUserId()).thenReturn(UUID.fromString(
                "00000000-0000-0000-0000-000000000001"));
    }

    @Test
    void consumesTokenChangesPasswordAndRevokesAllActiveSessions() {
        UUID userId = identity.getUserId();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(false);
        when(identityRepository.findByUserId(userId)).thenReturn(List.of(identity));
        when(identity.getProvider()).thenReturn(LoginProvider.LOCAL_PASSWORD);
        when(identity.isVerified()).thenReturn(false);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(customer));
        when(customer.getStatus()).thenReturn(CustomerStatus.PENDING_VERIFICATION);
        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId))
                .thenReturn(List.of(firstSession, secondSession));

        assertThat(service.confirm(EMAIL, "raw-reset-token", "new secure password").confirmed()).isTrue();

        verify(credentialService).setPassword(userId, "new secure password", NOW, false);
        verify(identity).markVerified();
        verify(identityRepository).saveAll(List.of(identity));
        verify(customer).activate();
        verify(customerRepository).save(customer);
        verify(firstSession).revoke(NOW, "PASSWORD_RESET");
        verify(secondSession).revoke(NOW, "PASSWORD_RESET");
        verify(refreshTokenRepository).saveAll(List.of(firstSession, secondSession));
    }

    @Test
    void mapsUnknownExpiredRevokedOrUsedTokenToUniformAuthenticationFailure() {
        when(tokenService.consume("invalid-token", NOW))
                .thenThrow(new IllegalStateException("Password reset token is not pending"));

        assertThatThrownBy(() -> service.confirm(EMAIL, "invalid-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
        verify(refreshTokenRepository, never()).saveAll(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsValidTokenWhenAccountIsDisabledWithoutChangingPasswordOrSessions() {
        UUID userId = identity.getUserId();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.DISABLED);

        assertThatThrownBy(() -> service.confirm(EMAIL, "raw-reset-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
        verify(refreshTokenRepository, never()).findByUserIdAndRevokedAtIsNull(userId);
    }

    @Test
    void rejectsValidTokenWhenAccountIsMissing() {
        UUID userId = identity.getUserId();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm(EMAIL, "raw-reset-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void rejectsValidTokenWhenAccountIsSoftDeleted() {
        UUID userId = identity.getUserId();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(true);

        assertThatThrownBy(() -> service.confirm(EMAIL, "raw-reset-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void reportsAnUnregisteredEmailWithoutConsumingTheResetToken() {
        when(identityRepository.findByProviderAndEmailIgnoreCase(
                LoginProvider.LOCAL_PASSWORD, "missing@example.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm(
                "MISSING@example.test", "raw-reset-token", "new secure password"))
                .isInstanceOfSatisfying(CustomerLoginException.class, exception ->
                        assertThat(exception.errorCode())
                                .isEqualTo("security.customer_login.email_not_registered"));

        verify(tokenService, never()).consume(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
    }
}
