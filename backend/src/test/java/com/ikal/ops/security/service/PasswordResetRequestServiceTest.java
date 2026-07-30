package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserStatus;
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

@ExtendWith(MockitoExtension.class)
class PasswordResetRequestServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T16:00:00Z");
    @Mock private UserIdentityRepository identityRepository;
    @Mock private AppUserRepository userRepository;
    @Mock private PasswordCredentialRepository credentialRepository;
    @Mock private PasswordResetTokenService tokenService;
    @Mock private PasswordResetTokenGenerator tokenGenerator;
    @Mock private PasswordResetEmailSender emailSender;
    @Mock private UserIdentity identity;
    @Mock private AppUser user;

    private PasswordResetRequestService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetRequestService(
                identityRepository, userRepository, credentialRepository, tokenService,
                tokenGenerator, Optional.of(emailSender), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void issuesAndEmailsShortLivedTokenForEligibleVerifiedLocalAccount() {
        UUID userId = UUID.randomUUID();
        when(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "user@example.com")).thenReturn(Optional.of(identity));
        when(identity.getUserId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(false);
        when(credentialRepository.existsById(userId)).thenReturn(true);
        when(tokenGenerator.generate()).thenReturn("raw-reset-token");

        assertThat(service.request(" USER@Example.COM ", "127.0.0.1").accepted()).isTrue();

        verify(tokenService).issue(
                userId, "raw-reset-token", NOW, NOW.plusSeconds(1800), "127.0.0.1");
        verify(emailSender).sendPasswordReset("user@example.com", "raw-reset-token");
    }

    @Test
    void unknownEmailReceivesSameAcceptedResponseWithoutCreatingToken() {
        when(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "missing@example.com")).thenReturn(Optional.empty());

        assertThat(service.request("missing@example.com", null).accepted()).isTrue();

        verify(tokenGenerator, never()).generate();
        verify(tokenService, never()).issue(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
        verify(emailSender, never()).sendPasswordReset(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void missingEmailProviderAlsoReturnsAcceptedWithoutCreatingUndeliverableToken() {
        PasswordResetRequestService withoutSender = new PasswordResetRequestService(
                identityRepository, userRepository, credentialRepository, tokenService,
                tokenGenerator, Optional.empty(), Clock.fixed(NOW, ZoneOffset.UTC));
        UUID userId = UUID.randomUUID();
        when(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "user@example.com")).thenReturn(Optional.of(identity));
        when(identity.getUserId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(credentialRepository.existsById(userId)).thenReturn(true);

        assertThat(withoutSender.request("user@example.com", null).accepted()).isTrue();
        verify(tokenGenerator, never()).generate();
    }

    @Test
    void disabledAccountReceivesSameAcceptedResponseWithoutCreatingToken() {
        UUID userId = arrangeUser(UserStatus.DISABLED, false, true);

        assertThat(service.request("user@example.com", "127.0.0.1").accepted()).isTrue();

        verify(tokenGenerator, never()).generate();
        verify(tokenService, never()).issue(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(emailSender, never()).sendPasswordReset(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deletedAccountOrMissingCredentialReceivesSameAcceptedResponse() {
        arrangeUser(UserStatus.ACTIVE, true, true);

        assertThat(service.request("user@example.com", null).accepted()).isTrue();
        verify(tokenGenerator, never()).generate();

        org.mockito.Mockito.reset(identityRepository, userRepository, credentialRepository);
        arrangeUser(UserStatus.ACTIVE, false, false);

        assertThat(service.request("user@example.com", null).accepted()).isTrue();
        verify(tokenGenerator, never()).generate();
    }

    private UUID arrangeUser(UserStatus status, boolean deleted, boolean hasCredential) {
        UUID userId = UUID.randomUUID();
        org.mockito.Mockito.lenient().when(identityRepository.findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
                LoginProvider.LOCAL_PASSWORD, "user@example.com")).thenReturn(Optional.of(identity));
        org.mockito.Mockito.lenient().when(identity.getUserId()).thenReturn(userId);
        org.mockito.Mockito.lenient().when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        org.mockito.Mockito.lenient().when(user.getId()).thenReturn(userId);
        org.mockito.Mockito.lenient().when(user.getStatus()).thenReturn(status);
        org.mockito.Mockito.lenient().when(user.isDeleted()).thenReturn(deleted);
        org.mockito.Mockito.lenient().when(credentialRepository.existsById(userId)).thenReturn(hasCredential);
        return userId;
    }
}
