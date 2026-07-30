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
import com.ikal.ops.security.dto.AppleOAuthAttachmentResponse;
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
class AppleOAuthAttachmentServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T13:30:00Z");
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private AppleIdentityVerifier verifier;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private UserIdentity existingIdentity;
    private AppleOAuthAttachmentService service;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        service = new AppleOAuthAttachmentService(
                currentUserResolver, verifier, identityRepository, Clock.fixed(NOW, ZoneOffset.UTC));
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                userId, UUID.randomUUID(), "existing-subject", Set.of(), Set.of()));
    }

    @Test
    void attachesVerifiedAppleIdentityToAuthenticatedUser() {
        when(verifier.verify("raw-token", "nonce")).thenReturn(
                new AppleIdentity("apple-sub", "relay@privaterelay.appleid.com"));
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.APPLE, "apple-sub"))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(List.of());
        when(identityRepository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        AppleOAuthAttachmentResponse response = service.attach("raw-token", "nonce");

        assertThat(response.provider()).isEqualTo(LoginProvider.APPLE);
        assertThat(response.email()).isEqualTo("relay@privaterelay.appleid.com");
        assertThat(response.verified()).isTrue();
        ArgumentCaptor<UserIdentity> captor = ArgumentCaptor.forClass(UserIdentity.class);
        verify(identityRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(userId);
        assertThat(captor.getValue().getProviderSubject()).isEqualTo("apple-sub");
        assertThat(captor.getValue().getLinkedAt()).isEqualTo(NOW);
    }

    @Test
    void isIdempotentForSameAppleSubjectAndRejectsAnotherOwner() {
        when(verifier.verify("raw-token", "nonce")).thenReturn(new AppleIdentity("apple-sub", null));
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.APPLE, "apple-sub"))
                .thenReturn(Optional.of(existingIdentity));
        when(existingIdentity.getUserId()).thenReturn(userId);
        when(existingIdentity.getProvider()).thenReturn(LoginProvider.APPLE);
        when(existingIdentity.isVerified()).thenReturn(true);

        service.attach("raw-token", "nonce");
        verify(identityRepository, never()).save(org.mockito.ArgumentMatchers.any());

        when(existingIdentity.getUserId()).thenReturn(UUID.randomUUID());
        assertThatThrownBy(() -> service.attach("raw-token", "nonce"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void rejectsDifferentAppleSubjectWhenCallerAlreadyHasAppleIdentity() {
        UserIdentity existingApple = org.mockito.Mockito.mock(UserIdentity.class);
        when(verifier.verify("raw-token", "nonce"))
                .thenReturn(new AppleIdentity("new-apple-sub", null));
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.APPLE, "new-apple-sub"))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(List.of(existingApple));
        when(existingApple.getProvider()).thenReturn(LoginProvider.APPLE);

        assertThatThrownBy(() -> service.attach("raw-token", "nonce"))
                .isInstanceOf(AccessDeniedException.class);

        verify(identityRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
