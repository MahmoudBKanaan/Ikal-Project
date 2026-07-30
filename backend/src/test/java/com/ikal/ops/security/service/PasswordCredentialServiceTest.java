package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.repository.PasswordCredentialRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PasswordCredentialServiceTest {

    @Test
    void hashesBeforePersistingANewCredential() {
        PasswordCredentialRepository repository = mock(PasswordCredentialRepository.class);
        PasswordHashService hasher = mock(PasswordHashService.class);
        PasswordCredentialService service = new PasswordCredentialService(repository, hasher);
        UUID userId = UUID.randomUUID();
        Instant changedAt = Instant.parse("2026-07-13T10:00:00Z");
        String encodedHash = "$2a$12$01234567890123456789012345678901234567890123456789012";
        when(repository.findById(userId)).thenReturn(Optional.empty());
        when(hasher.hash("raw-password")).thenReturn(encodedHash);

        service.setPassword(userId, "raw-password", changedAt, true);

        ArgumentCaptor<PasswordCredential> credential = ArgumentCaptor.forClass(PasswordCredential.class);
        verify(hasher).hash("raw-password");
        verify(repository).save(credential.capture());
        assertThat(credential.getValue().getPasswordHash()).isEqualTo(encodedHash).doesNotContain("raw-password");
        assertThat(credential.getValue().isForceReset()).isTrue();
    }

    @Test
    void verifiesAgainstTheStoredHash() {
        PasswordCredentialRepository repository = mock(PasswordCredentialRepository.class);
        PasswordHashService hasher = mock(PasswordHashService.class);
        PasswordCredentialService service = new PasswordCredentialService(repository, hasher);
        UUID userId = UUID.randomUUID();
        String encodedHash = "$2a$12$01234567890123456789012345678901234567890123456789012";
        PasswordCredential credential =
                new PasswordCredential(userId, encodedHash, Instant.parse("2026-07-13T10:00:00Z"), false);
        when(repository.findById(userId)).thenReturn(Optional.of(credential));
        when(hasher.matches("raw-password", encodedHash)).thenReturn(true);

        assertThat(service.matches(userId, "raw-password")).isTrue();
        verify(hasher).matches("raw-password", encodedHash);
    }
}
