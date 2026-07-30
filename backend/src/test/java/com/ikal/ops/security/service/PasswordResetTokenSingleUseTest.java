package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.PasswordResetTokenStatus;
import com.ikal.ops.security.repository.PasswordResetTokenRepository;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.Lock;

@ExtendWith(MockitoExtension.class)
class PasswordResetTokenSingleUseTest {

    private static final Instant ISSUED_AT = Instant.parse("2026-07-13T10:00:00Z");
    private static final String HASH = "a".repeat(64);

    @Mock private PasswordResetTokenRepository repository;
    @Mock private RefreshTokenHashService hashService;
    private PasswordResetTokenService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetTokenService(repository, hashService);
    }

    @Test
    void firstConsumptionMarksTokenUsedAndReplayFailsWithoutSecondSave() {
        PasswordResetToken token = pendingToken();
        when(hashService.hash("raw-reset-token")).thenReturn(HASH);
        when(repository.findLockedByTokenHash(HASH)).thenReturn(Optional.of(token));
        when(repository.save(token)).thenReturn(token);

        PasswordResetToken consumed = service.consume("raw-reset-token", ISSUED_AT.plusSeconds(60));

        assertThat(consumed.getStatus()).isEqualTo(PasswordResetTokenStatus.USED);
        assertThat(consumed.getUsedAt()).isEqualTo(ISSUED_AT.plusSeconds(60));
        assertThatThrownBy(() -> service.consume("raw-reset-token", ISSUED_AT.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Password reset token is not pending");
        verify(repository, times(2)).findLockedByTokenHash(HASH);
        verify(repository, times(1)).save(token);
    }

    @Test
    void expiredTokenCannotBeConsumedAndTransitionsToExpired() {
        PasswordResetToken token = new PasswordResetToken(
                UUID.randomUUID(), HASH, ISSUED_AT, ISSUED_AT.plusSeconds(60), null);
        when(hashService.hash("expired-token")).thenReturn(HASH);
        when(repository.findLockedByTokenHash(HASH)).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.consume("expired-token", ISSUED_AT.plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Password reset token has expired");

        assertThat(token.getStatus()).isEqualTo(PasswordResetTokenStatus.EXPIRED);
        verify(repository, never()).save(token);
    }

    @Test
    void revokedTokenCannotBeConsumedEvenWithMatchingHash() {
        PasswordResetToken token = pendingToken();
        token.revoke(ISSUED_AT.plusSeconds(10));
        when(hashService.hash("revoked-token")).thenReturn(HASH);
        when(repository.findLockedByTokenHash(HASH)).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.consume("revoked-token", ISSUED_AT.plusSeconds(20)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Password reset token is not pending");

        verify(repository, never()).save(token);
    }

    @Test
    void rawTokenIsHashedBeforeLockedLookupAndNeverUsedAsQueryValue() {
        when(hashService.hash("raw-reset-token")).thenReturn(HASH);
        when(repository.findLockedByTokenHash(HASH)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consume("raw-reset-token", ISSUED_AT.plusSeconds(1)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(repository).findLockedByTokenHash(HASH);
        verify(repository, never()).findLockedByTokenHash("raw-reset-token");
    }

    @Test
    void repositorySerializesConcurrentConsumptionWithPessimisticWriteLock() throws Exception {
        Lock lock = PasswordResetTokenRepository.class
                .getMethod("findLockedByTokenHash", String.class)
                .getAnnotation(Lock.class);

        assertThat(lock).isNotNull();
        assertThat(lock.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    private static PasswordResetToken pendingToken() {
        return new PasswordResetToken(
                UUID.randomUUID(), HASH, ISSUED_AT, ISSUED_AT.plusSeconds(900), "127.0.0.1");
    }
}
