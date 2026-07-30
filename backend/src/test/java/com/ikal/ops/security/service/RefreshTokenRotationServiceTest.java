package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.RefreshTokenRotationResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class RefreshTokenRotationServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T18:00:00Z");
    @Mock private RefreshTokenRepository repository;
    @Mock private AppUserRepository appUserRepository;
    @Mock private RefreshTokenHashService hashService;
    @Mock private RefreshTokenGenerator generator;
    @Mock private RefreshToken current;
    @Mock private RefreshToken savedReplacement;
    private RefreshTokenRotationService service;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenRotationService(
                repository, appUserRepository, hashService, generator, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void rotatesUsableTokenUnderLockAndPersistsOnlyReplacementHash() {
        UUID userId = UUID.randomUUID();
        UUID familyId = UUID.randomUUID();
        UUID replacementId = UUID.randomUUID();
        when(hashService.hash("presented-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(current));
        when(current.getRevokedAt()).thenReturn(null);
        when(current.isUsableAt(NOW)).thenReturn(true);
        when(current.getUserId()).thenReturn(userId);
        AppUser activeUser = org.mockito.Mockito.mock(AppUser.class);
        when(activeUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(activeUser.isDeleted()).thenReturn(false);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(current.getTokenFamilyId()).thenReturn(familyId);
        when(generator.generate()).thenReturn("new-raw-refresh-token");
        when(hashService.hash("new-raw-refresh-token")).thenReturn("b".repeat(64));
        when(repository.save(org.mockito.ArgumentMatchers.any(RefreshToken.class)))
                .thenReturn(savedReplacement);
        when(savedReplacement.getId()).thenReturn(replacementId);

        RefreshTokenRotationResponse response = service.rotate("presented-token");

        assertThat(response).isEqualTo(new RefreshTokenRotationResponse(
                "new-raw-refresh-token", "Bearer", NOW.plusSeconds(30L * 24 * 60 * 60)));
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository, times(2)).save(captor.capture());
        RefreshToken persistedReplacement = captor.getAllValues().getFirst();
        assertThat(persistedReplacement.getUserId()).isEqualTo(userId);
        assertThat(persistedReplacement.getTokenHash()).isEqualTo("b".repeat(64));
        assertThat(persistedReplacement.getTokenHash()).doesNotContain("new-raw-refresh-token");
        assertThat(persistedReplacement.getTokenFamilyId()).isEqualTo(familyId);
        assertThat(persistedReplacement.getIssuedAt()).isEqualTo(NOW);
        assertThat(persistedReplacement.getExpiresAt()).isEqualTo(NOW.plus(RefreshTokenRotationService.REFRESH_TOKEN_TTL));
        assertThat(persistedReplacement.getRevokedAt()).isNull();
        verify(current).rotate(replacementId, NOW);
        verify(repository).save(current);
    }

    @Test
    void replayRevokesEveryStillActiveTokenInFamily() {
        UUID familyId = UUID.randomUUID();
        RefreshToken activeFamilyMember = org.mockito.Mockito.mock(RefreshToken.class);
        when(hashService.hash("reused-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(current));
        when(current.getRevokedAt()).thenReturn(NOW.minusSeconds(10));
        when(current.getTokenFamilyId()).thenReturn(familyId);
        when(repository.findByTokenFamilyId(familyId)).thenReturn(List.of(current, activeFamilyMember));
        when(activeFamilyMember.getRevokedAt()).thenReturn(null);

        assertThatThrownBy(() -> service.rotate("reused-token"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(activeFamilyMember).revoke(NOW, "REUSE_DETECTED");
        verify(repository).saveAll(List.of(current, activeFamilyMember));
        verify(generator, never()).generate();
    }

    @Test
    void replayDoesNotRevokeAlreadyRevokedFamilyMemberAgain() {
        UUID familyId = UUID.randomUUID();
        RefreshToken alreadyRevoked = org.mockito.Mockito.mock(RefreshToken.class);
        RefreshToken active = org.mockito.Mockito.mock(RefreshToken.class);
        when(hashService.hash("reused-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(current));
        when(current.getRevokedAt()).thenReturn(NOW.minusSeconds(10));
        when(current.getTokenFamilyId()).thenReturn(familyId);
        when(repository.findByTokenFamilyId(familyId)).thenReturn(List.of(current, alreadyRevoked, active));
        when(alreadyRevoked.getRevokedAt()).thenReturn(NOW.minusSeconds(5));
        when(active.getRevokedAt()).thenReturn(null);

        assertThatThrownBy(() -> service.rotate("reused-token"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(alreadyRevoked, never()).revoke(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(active).revoke(NOW, "REUSE_DETECTED");
        verify(repository).saveAll(List.of(current, alreadyRevoked, active));
        verify(generator, never()).generate();
    }

    @Test
    void rejectsExpiredTokenWithoutGeneratingReplacement() {
        when(hashService.hash("expired-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(current));
        when(current.getRevokedAt()).thenReturn(null);
        when(current.isUsableAt(NOW)).thenReturn(false);

        assertThatThrownBy(() -> service.rotate("expired-token"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");
        verify(generator, never()).generate();
        verify(appUserRepository, never()).findById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsUnknownTokenWithGenericAuthenticationFailure() {
        when(hashService.hash("unknown-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rotate("unknown-token"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(generator, never()).generate();
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAndRevokesTokenWhenOwningAccountIsDisabled() {
        UUID userId = UUID.randomUUID();
        AppUser disabledUser = org.mockito.Mockito.mock(AppUser.class);
        when(hashService.hash("disabled-account-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(current));
        when(current.getRevokedAt()).thenReturn(null);
        when(current.isUsableAt(NOW)).thenReturn(true);
        when(current.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(disabledUser));
        when(disabledUser.getStatus()).thenReturn(UserStatus.DISABLED);

        assertThatThrownBy(() -> service.rotate("disabled-account-token"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(current).revoke(NOW, "ACCOUNT_NOT_ACTIVE");
        verify(repository).save(current);
        verify(generator, never()).generate();
    }

    @Test
    void rejectsTokenWhenOwningAccountNoLongerExists() {
        UUID userId = UUID.randomUUID();
        when(hashService.hash("orphan-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(current));
        when(current.getRevokedAt()).thenReturn(null);
        when(current.isUsableAt(NOW)).thenReturn(true);
        when(current.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rotate("orphan-token"))
                .isInstanceOf(BadCredentialsException.class);

        verify(current).revoke(NOW, "ACCOUNT_NOT_ACTIVE");
        verify(repository).save(current);
        verify(generator, never()).generate();
    }

    @Test
    void rejectsAndRevokesTokenWhenOwningAccountIsSoftDeleted() {
        UUID userId = UUID.randomUUID();
        AppUser deletedUser = org.mockito.Mockito.mock(AppUser.class);
        when(hashService.hash("deleted-account-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(current));
        when(current.getRevokedAt()).thenReturn(null);
        when(current.isUsableAt(NOW)).thenReturn(true);
        when(current.getUserId()).thenReturn(userId);
        when(appUserRepository.findById(userId)).thenReturn(Optional.of(deletedUser));
        when(deletedUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(deletedUser.isDeleted()).thenReturn(true);

        assertThatThrownBy(() -> service.rotate("deleted-account-token"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");

        verify(current).revoke(NOW, "ACCOUNT_NOT_ACTIVE");
        verify(repository).save(current);
        verify(generator, never()).generate();
    }

    @Test
    void repositoryLookupUsesPessimisticWriteLockForSingleUseRotation() throws Exception {
        Lock lock = RefreshTokenRepository.class
                .getMethod("findLockedByTokenHash", String.class)
                .getAnnotation(Lock.class);

        assertThat(lock).isNotNull();
        assertThat(lock.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    @Test
    void rawPresentedTokenIsHashedBeforeRepositoryLookup() {
        when(hashService.hash("raw-presented-token")).thenReturn("f".repeat(64));
        when(repository.findLockedByTokenHash("f".repeat(64))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rotate("raw-presented-token"))
                .isInstanceOf(BadCredentialsException.class);

        verify(repository).findLockedByTokenHash("f".repeat(64));
        verify(repository, never()).findLockedByTokenHash("raw-presented-token");
    }

    @Test
    void replayFailureDoesNotRollBackFamilyRevocation() throws Exception {
        Transactional transactional = RefreshTokenRotationService.class
                .getMethod("rotate", String.class)
                .getAnnotation(Transactional.class);

        assertThat(transactional).isNotNull();
        assertThat(transactional.noRollbackFor()).contains(BadCredentialsException.class);
    }
}
