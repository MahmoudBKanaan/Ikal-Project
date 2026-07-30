package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.dto.GoogleOAuthAttachmentResponse;
import com.ikal.ops.security.repository.UserIdentityRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class GoogleOAuthAttachmentServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T12:30:00Z");
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private GoogleIdentityVerifier verifier;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private UserIdentity savedIdentity;
    private GoogleOAuthAttachmentService service;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        service = new GoogleOAuthAttachmentService(
                currentUserResolver, verifier, identityRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void attachesVerifiedGoogleIdentityToAuthenticatedUser() {
        UUID identityId = UUID.randomUUID();
        arrangeCurrentUser();
        when(verifier.verify("raw-id-token")).thenReturn(new GoogleIdentity("google-sub", "user@example.com"));
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(List.of());
        when(identityRepository.save(org.mockito.ArgumentMatchers.any())).thenReturn(savedIdentity);
        when(savedIdentity.getId()).thenReturn(identityId);
        when(savedIdentity.getProvider()).thenReturn(LoginProvider.GOOGLE);
        when(savedIdentity.getEmail()).thenReturn("user@example.com");
        when(savedIdentity.isVerified()).thenReturn(true);

        GoogleOAuthAttachmentResponse response = service.attach("raw-id-token");

        assertThat(response).isEqualTo(new GoogleOAuthAttachmentResponse(
                identityId, LoginProvider.GOOGLE, "user@example.com", true));
        ArgumentCaptor<UserIdentity> captor = ArgumentCaptor.forClass(UserIdentity.class);
        verify(identityRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(userId);
        assertThat(captor.getValue().getProviderSubject()).isEqualTo("google-sub");
        assertThat(captor.getValue().isVerified()).isTrue();
        assertThat(captor.getValue().getLinkedAt()).isEqualTo(NOW);
    }

    @Test
    void isIdempotentWhenSameGoogleSubjectIsAlreadyAttachedToCaller() {
        arrangeCurrentUser();
        when(verifier.verify("raw-id-token")).thenReturn(new GoogleIdentity("google-sub", "user@example.com"));
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.of(savedIdentity));
        when(savedIdentity.getUserId()).thenReturn(userId);
        when(savedIdentity.getProvider()).thenReturn(LoginProvider.GOOGLE);
        when(savedIdentity.getEmail()).thenReturn("user@example.com");
        when(savedIdentity.isVerified()).thenReturn(true);

        service.attach("raw-id-token");

        verify(identityRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsGoogleSubjectOwnedByAnotherUser() {
        arrangeCurrentUser();
        when(verifier.verify("raw-id-token")).thenReturn(new GoogleIdentity("google-sub", "user@example.com"));
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.of(savedIdentity));
        when(savedIdentity.getUserId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service.attach("raw-id-token"))
                .isInstanceOf(AccessDeniedException.class);
        verify(identityRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDifferentGoogleSubjectWhenCallerAlreadyHasGoogleIdentity() {
        arrangeCurrentUser();
        UserIdentity existingGoogle = org.mockito.Mockito.mock(UserIdentity.class);
        when(verifier.verify("raw-id-token"))
                .thenReturn(new GoogleIdentity("new-google-sub", "user@example.com"));
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.GOOGLE, "new-google-sub"))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(List.of(existingGoogle));
        when(existingGoogle.getProvider()).thenReturn(LoginProvider.GOOGLE);

        assertThatThrownBy(() -> service.attach("raw-id-token"))
                .isInstanceOf(AccessDeniedException.class);

        verify(identityRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private void arrangeCurrentUser() {
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                userId, UUID.randomUUID(), "existing-login-subject", Set.of(), Set.of()));
    }
}
