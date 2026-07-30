package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LogoutServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T19:00:00Z");
    @Mock private RefreshTokenRepository repository;
    @Mock private RefreshTokenHashService hashService;
    @Mock private RefreshToken token;
    private LogoutService service;

    @BeforeEach
    void setUp() {
        service = new LogoutService(repository, hashService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void hashesLocksAndRevokesPresentedRefreshToken() {
        when(hashService.hash("raw-refresh-token")).thenReturn("a".repeat(64));
        when(repository.findLockedByTokenHash("a".repeat(64))).thenReturn(Optional.of(token));
        when(token.getRevokedAt()).thenReturn(null);

        assertThat(service.logout("raw-refresh-token").loggedOut()).isTrue();

        verify(token).revoke(NOW, "LOGOUT");
        verify(repository).save(token);
    }

    @Test
    void unknownTokenReturnsSameSuccessfulResponseWithoutWriting() {
        when(hashService.hash("unknown-token")).thenReturn("b".repeat(64));
        when(repository.findLockedByTokenHash("b".repeat(64))).thenReturn(Optional.empty());

        assertThat(service.logout("unknown-token").loggedOut()).isTrue();
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void repeatedLogoutIsIdempotent() {
        when(hashService.hash("revoked-token")).thenReturn("c".repeat(64));
        when(repository.findLockedByTokenHash("c".repeat(64))).thenReturn(Optional.of(token));
        when(token.getRevokedAt()).thenReturn(NOW.minusSeconds(10));

        assertThat(service.logout("revoked-token").loggedOut()).isTrue();
        verify(token, never()).revoke(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(repository, never()).save(token);
    }
}
