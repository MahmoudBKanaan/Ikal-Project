package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.dto.UserSessionResponse;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SessionRevocationServiceTest {

    @Mock
    private RefreshTokenRepository tokens;

    @Mock
    private RefreshToken newer;

    @Mock
    private RefreshToken older;

    @Test
    void listsActiveSessionsWithoutTokenSecretsNewestFirst() {
        UUID userId = UUID.randomUUID();
        UUID newerId = UUID.randomUUID();
        UUID olderId = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T12:00:00Z");
        Instant olderIssued = Instant.parse("2026-01-01T10:00:00Z");
        Instant newerIssued = Instant.parse("2026-01-01T11:00:00Z");
        when(older.getId()).thenReturn(olderId);
        when(older.getIssuedAt()).thenReturn(olderIssued);
        when(older.getExpiresAt()).thenReturn(olderIssued.plusSeconds(3600));
        when(older.getLastUsedAt()).thenReturn(null);
        when(older.isUsableAt(now)).thenReturn(true);
        when(newer.getId()).thenReturn(newerId);
        when(newer.getIssuedAt()).thenReturn(newerIssued);
        when(newer.getExpiresAt()).thenReturn(newerIssued.plusSeconds(3600));
        when(newer.getLastUsedAt()).thenReturn(newerIssued);
        when(newer.isUsableAt(now)).thenReturn(true);
        when(tokens.findByUserIdAndRevokedAtIsNull(userId)).thenReturn(List.of(older, newer));
        SessionRevocationService service =
                new SessionRevocationService(tokens, Clock.fixed(now, ZoneOffset.UTC));

        List<UserSessionResponse> sessions = service.listSessions(userId);

        assertThat(sessions).extracting(UserSessionResponse::id).containsExactly(newerId, olderId);
        assertThat(sessions.getFirst().active()).isTrue();
        assertThat(java.util.Arrays.stream(UserSessionResponse.class.getRecordComponents())
                        .map(java.lang.reflect.RecordComponent::getName))
                .doesNotContain("tokenHash", "tokenFamilyId", "revocationReason");
        verify(newer, org.mockito.Mockito.never()).getTokenHash();
        verify(older, org.mockito.Mockito.never()).getTokenHash();
    }

    @Test
    void revokeAllPersistsRevokedRefreshTokens() {
        UUID userId = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T12:00:00Z");
        RefreshToken token =
                new RefreshToken(
                        userId,
                        "a".repeat(64),
                        UUID.randomUUID(),
                        Instant.parse("2026-01-01T11:00:00Z"),
                        Instant.parse("2026-01-01T13:00:00Z"));
        when(tokens.findByUserIdAndRevokedAtIsNull(userId)).thenReturn(List.of(token));
        AuditService auditService = org.mockito.Mockito.mock(AuditService.class);
        SessionRevocationService service =
                new SessionRevocationService(tokens, auditService, Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.revokeAll(userId).revokedRefreshTokens()).isEqualTo(1);
        assertThat(token.getRevokedAt()).isEqualTo(now);
        verify(tokens).saveAll(List.of(token));
        verify(auditService).recordSessionsRevoked(userId, 1);
    }
}
