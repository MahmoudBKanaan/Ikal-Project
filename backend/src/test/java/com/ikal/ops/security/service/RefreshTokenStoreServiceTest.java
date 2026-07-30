package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RefreshTokenStoreServiceTest {

    private static final String HASH = "d".repeat(64);

    @Test
    void hashesRawTokenBeforePersistence() {
        RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
        RefreshTokenHashService hashService = mock(RefreshTokenHashService.class);
        RefreshTokenStoreService service = new RefreshTokenStoreService(repository, hashService);
        UUID userId = UUID.randomUUID();
        UUID familyId = UUID.randomUUID();
        Instant issuedAt = Instant.parse("2026-07-13T10:00:00Z");
        when(hashService.hash("raw-refresh-token")).thenReturn(HASH);
        when(repository.save(org.mockito.ArgumentMatchers.any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken stored = service.store(
                userId, "raw-refresh-token", familyId, issuedAt, issuedAt.plusSeconds(3600));

        ArgumentCaptor<RefreshToken> persisted = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(persisted.capture());
        assertThat(stored.getTokenHash()).isEqualTo(HASH);
        assertThat(persisted.getValue().getTokenHash()).isEqualTo(HASH).doesNotContain("raw-refresh-token");
    }

    @Test
    void hashesRawTokenBeforeLookup() {
        RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
        RefreshTokenHashService hashService = mock(RefreshTokenHashService.class);
        RefreshTokenStoreService service = new RefreshTokenStoreService(repository, hashService);
        when(hashService.hash("raw-refresh-token")).thenReturn(HASH);
        when(repository.findByTokenHash(HASH)).thenReturn(Optional.empty());

        assertThat(service.find("raw-refresh-token")).isEmpty();

        verify(hashService).hash("raw-refresh-token");
        verify(repository).findByTokenHash(HASH);
    }
}
