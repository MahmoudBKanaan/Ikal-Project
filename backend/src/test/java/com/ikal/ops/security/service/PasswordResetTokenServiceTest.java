package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.PasswordResetTokenStatus;
import com.ikal.ops.security.repository.PasswordResetTokenRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PasswordResetTokenServiceTest {

    private static final String HASH = "a".repeat(64);

    @Test
    void hashesBeforeIssueAndRevokesEarlierPendingTokens() {
        PasswordResetTokenRepository repository = mock(PasswordResetTokenRepository.class);
        RefreshTokenHashService hashService = mock(RefreshTokenHashService.class);
        PasswordResetTokenService service = new PasswordResetTokenService(repository, hashService);
        UUID userId = UUID.randomUUID();
        Instant issuedAt = Instant.parse("2026-07-13T10:00:00Z");
        PasswordResetToken previous = new PasswordResetToken(
                userId, "b".repeat(64), issuedAt.minusSeconds(60), issuedAt.plusSeconds(600), null);
        when(repository.findByUserIdAndStatus(userId, PasswordResetTokenStatus.PENDING))
                .thenReturn(List.of(previous));
        when(hashService.hash("raw-reset-token")).thenReturn(HASH);
        when(repository.save(org.mockito.ArgumentMatchers.any(PasswordResetToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PasswordResetToken issued = service.issue(
                userId, "raw-reset-token", issuedAt, issuedAt.plusSeconds(900), "127.0.0.1");

        assertThat(previous.getStatus()).isEqualTo(PasswordResetTokenStatus.REVOKED);
        assertThat(issued.getTokenHash()).isEqualTo(HASH).doesNotContain("raw-reset-token");
        verify(hashService).hash("raw-reset-token");
        verify(repository).saveAll(List.of(previous));
        verify(repository).save(issued);
    }

    @Test
    void hashesBeforeLookupAndConsumesOnlyOnce() {
        PasswordResetTokenRepository repository = mock(PasswordResetTokenRepository.class);
        RefreshTokenHashService hashService = mock(RefreshTokenHashService.class);
        PasswordResetTokenService service = new PasswordResetTokenService(repository, hashService);
        Instant issuedAt = Instant.parse("2026-07-13T10:00:00Z");
        PasswordResetToken token = new PasswordResetToken(
                UUID.randomUUID(), HASH, issuedAt, issuedAt.plusSeconds(900), null);
        when(hashService.hash("raw-reset-token")).thenReturn(HASH);
        when(repository.findLockedByTokenHash(HASH)).thenReturn(Optional.of(token));
        when(repository.save(token)).thenReturn(token);

        PasswordResetToken consumed = service.consume("raw-reset-token", issuedAt.plusSeconds(60));

        assertThat(consumed.getStatus()).isEqualTo(PasswordResetTokenStatus.USED);
        verify(repository).findLockedByTokenHash(HASH);
        verify(repository).save(token);
    }
}
