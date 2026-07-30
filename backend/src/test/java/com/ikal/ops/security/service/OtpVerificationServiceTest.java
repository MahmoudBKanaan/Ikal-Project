package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.OtpStatus;
import com.ikal.ops.security.domain.OtpVerification;
import com.ikal.ops.security.repository.OtpVerificationRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OtpVerificationServiceTest {

    private static final String HASH =
            "$2a$10$abcdefghijklmnopqrstuvABCDEFGHIJKLMNOPQRSTUVWXYZ9081726354";

    @Test
    void hashesBeforeIssuingAndPersistingChallenge() {
        OtpVerificationRepository repository = mock(OtpVerificationRepository.class);
        OtpHashService hashService = mock(OtpHashService.class);
        OtpVerificationService service = new OtpVerificationService(repository, hashService);
        Instant expiresAt = Instant.parse("2026-07-13T10:05:00Z");
        when(hashService.hash("123456")).thenReturn(HASH);
        when(repository.save(org.mockito.ArgumentMatchers.any(OtpVerification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OtpVerification issued = service.issue("+966500000000", "LOGIN", "123456", expiresAt, "127.0.0.1");

        ArgumentCaptor<OtpVerification> persisted = ArgumentCaptor.forClass(OtpVerification.class);
        verify(repository).save(persisted.capture());
        assertThat(issued.getOtpHash()).isEqualTo(HASH).doesNotContain("123456");
        assertThat(issued.getMaxAttempts()).isEqualTo(OtpVerification.DEFAULT_MAX_ATTEMPTS);
        assertThat(persisted.getValue().getOtpHash()).isEqualTo(HASH);
    }

    @Test
    void verifiesAgainstHashAndRecordsFailedAttempts() {
        OtpVerificationRepository repository = mock(OtpVerificationRepository.class);
        OtpHashService hashService = mock(OtpHashService.class);
        OtpVerificationService service = new OtpVerificationService(repository, hashService);
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-07-13T10:00:00Z");
        OtpVerification challenge =
                new OtpVerification("+966500000000", "LOGIN", HASH, now.plusSeconds(300), null);
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));
        when(hashService.matches("000000", HASH)).thenReturn(false);

        assertThat(service.verify(id, "000000", now)).isFalse();
        assertThat(challenge.getAttempts()).isEqualTo(1);
        assertThat(challenge.getStatus()).isEqualTo(OtpStatus.PENDING);
        verify(repository).save(challenge);
        verify(repository).findLockedById(id);
    }

    @Test
    void expiresChallengeBeforeComparingPresentedOtp() {
        OtpVerificationRepository repository = mock(OtpVerificationRepository.class);
        OtpHashService hashService = mock(OtpHashService.class);
        OtpVerificationService service = new OtpVerificationService(repository, hashService);
        UUID id = UUID.randomUUID();
        Instant expiresAt = Instant.parse("2026-07-13T10:00:00Z");
        OtpVerification challenge =
                new OtpVerification("+966500000000", "LOGIN", HASH, expiresAt, null);
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));

        assertThat(service.verify(id, "123456", expiresAt)).isFalse();
        assertThat(challenge.getStatus()).isEqualTo(OtpStatus.EXPIRED);
        verify(hashService, never()).matches("123456", HASH);
        verify(repository).save(challenge);
    }

    @Test
    void batchExpiresAllPendingChallengesAtOrBeforeCutoff() {
        OtpVerificationRepository repository = mock(OtpVerificationRepository.class);
        OtpHashService hashService = mock(OtpHashService.class);
        OtpVerificationService service = new OtpVerificationService(repository, hashService);
        Instant cutoff = Instant.parse("2026-07-13T10:00:00Z");
        OtpVerification first =
                new OtpVerification("+966500000001", "LOGIN", HASH, cutoff.minusSeconds(1), null);
        OtpVerification second =
                new OtpVerification("+966500000002", "REGISTER", HASH, cutoff, null);
        when(repository.findByStatusAndExpiresAtLessThanEqual(OtpStatus.PENDING, cutoff))
                .thenReturn(List.of(first, second));

        assertThat(service.expirePending(cutoff)).isEqualTo(2);
        assertThat(first.getStatus()).isEqualTo(OtpStatus.EXPIRED);
        assertThat(second.getStatus()).isEqualTo(OtpStatus.EXPIRED);
        verify(repository).saveAll(List.of(first, second));
    }

    @Test
    void rejectsVerificationOfTerminalChallengeWithoutHashComparison() {
        OtpVerificationRepository repository = mock(OtpVerificationRepository.class);
        OtpHashService hashService = mock(OtpHashService.class);
        OtpVerificationService service = new OtpVerificationService(repository, hashService);
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-07-13T10:00:00Z");
        OtpVerification verified =
                new OtpVerification("+966500000003", "LOGIN", HASH, now.plusSeconds(300), null);
        verified.verify(now);
        when(repository.findLockedById(id)).thenReturn(Optional.of(verified));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.verify(id, "123456", now.plusSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("OTP is not pending");
        verify(hashService, never()).matches("123456", HASH);
    }

    @Test
    void successfulOtpCanBeConsumedOnlyOnce() {
        OtpVerificationRepository repository = mock(OtpVerificationRepository.class);
        OtpHashService hashService = mock(OtpHashService.class);
        OtpVerificationService service = new OtpVerificationService(repository, hashService);
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-07-13T10:00:00Z");
        OtpVerification challenge =
                new OtpVerification("+966500000000", "LOGIN", HASH, now.plusSeconds(300), null);
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));
        when(hashService.matches("123456", HASH)).thenReturn(true);

        assertThat(service.verify(id, "123456", now)).isTrue();
        assertThat(challenge.getStatus()).isEqualTo(OtpStatus.VERIFIED);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> service.verify(id, "123456", now.plusSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("OTP is not pending");

        verify(repository, org.mockito.Mockito.times(2)).findLockedById(id);
        verify(repository).save(challenge);
    }
}
