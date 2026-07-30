package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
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
    @Mock private PasswordResetTokenService tokenService;
    @Mock private PasswordCredentialService credentialService;
    @Mock private AppUserRepository appUserRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordResetToken resetToken;
    @Mock private RefreshToken firstSession;
    @Mock private RefreshToken secondSession;
    @Mock private AppUser user;
    private PasswordResetConfirmService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetConfirmService(
                tokenService, credentialService, appUserRepository, refreshTokenRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void consumesTokenChangesPasswordAndRevokesAllActiveSessions() {
        UUID userId = UUID.randomUUID();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(false);
        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId))
                .thenReturn(List.of(firstSession, secondSession));

        assertThat(service.confirm("raw-reset-token", "new secure password").confirmed()).isTrue();

        verify(credentialService).setPassword(userId, "new secure password", NOW, false);
        verify(firstSession).revoke(NOW, "PASSWORD_RESET");
        verify(secondSession).revoke(NOW, "PASSWORD_RESET");
        verify(refreshTokenRepository).saveAll(List.of(firstSession, secondSession));
    }

    @Test
    void mapsUnknownExpiredRevokedOrUsedTokenToUniformAuthenticationFailure() {
        when(tokenService.consume("invalid-token", NOW))
                .thenThrow(new IllegalStateException("Password reset token is not pending"));

        assertThatThrownBy(() -> service.confirm("invalid-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
        verify(refreshTokenRepository, never()).saveAll(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsValidTokenWhenAccountIsDisabledWithoutChangingPasswordOrSessions() {
        UUID userId = UUID.randomUUID();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.DISABLED);

        assertThatThrownBy(() -> service.confirm("raw-reset-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
        verify(refreshTokenRepository, never()).findByUserIdAndRevokedAtIsNull(userId);
    }

    @Test
    void rejectsValidTokenWhenAccountIsMissing() {
        UUID userId = UUID.randomUUID();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm("raw-reset-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void rejectsValidTokenWhenAccountIsSoftDeleted() {
        UUID userId = UUID.randomUUID();
        when(tokenService.consume("raw-reset-token", NOW)).thenReturn(resetToken);
        when(resetToken.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(true);

        assertThatThrownBy(() -> service.confirm("raw-reset-token", "new secure password"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(credentialService, never()).setPassword(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
    }
}
