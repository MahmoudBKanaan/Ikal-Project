package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.domain.OtpStatus;
import com.ikal.ops.security.domain.OtpVerification;
import com.ikal.ops.security.repository.OtpVerificationRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.Lock;

@ExtendWith(MockitoExtension.class)
class OtpAbuseTest {

    private static final Instant NOW = Instant.parse("2026-07-13T15:00:00Z");
    private static final String HASH =
            "$2a$10$01234567890123456789012345678901234567890123456789012";

    @Mock private OtpVerificationRepository repository;
    @Mock private OtpHashService hashService;
    private OtpVerificationService service;

    @BeforeEach
    void setUp() {
        service = new OtpVerificationService(repository, hashService);
    }

    @Test
    void repeatedWrongCodesLockChallengeAtConfiguredMaximum() {
        UUID id = UUID.randomUUID();
        OtpVerification challenge = challenge(5, NOW.plusSeconds(300));
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));
        when(hashService.matches("000000", HASH)).thenReturn(false);

        for (int attempt = 1; attempt <= 5; attempt++) {
            assertThat(service.verify(id, "000000", NOW.plusSeconds(attempt))).isFalse();
            assertThat(challenge.getAttempts()).isEqualTo(attempt);
        }

        assertThat(challenge.getStatus()).isEqualTo(OtpStatus.LOCKED);
        assertThat(challenge.isTerminal()).isTrue();
        verify(hashService, times(5)).matches("000000", HASH);
        verify(repository, times(5)).save(challenge);
    }

    @Test
    void correctCodeCannotBypassAttemptLockoutAndIsNotComparedAgain() {
        UUID id = UUID.randomUUID();
        OtpVerification challenge = challenge(2, NOW.plusSeconds(300));
        challenge.recordFailedAttempt();
        challenge.recordFailedAttempt();
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));

        assertThatThrownBy(() -> service.verify(id, "123456", NOW.plusSeconds(3)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("OTP is not pending");

        verify(hashService, never()).matches("123456", HASH);
        verify(repository, never()).save(challenge);
        assertThat(challenge.getStatus()).isEqualTo(OtpStatus.LOCKED);
    }

    @Test
    void successfulOtpReplayIsRejectedWithoutSecondHashComparison() {
        UUID id = UUID.randomUUID();
        OtpVerification challenge = challenge(5, NOW.plusSeconds(300));
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));
        when(hashService.matches("123456", HASH)).thenReturn(true);

        assertThat(service.verify(id, "123456", NOW.plusSeconds(1))).isTrue();
        assertThatThrownBy(() -> service.verify(id, "123456", NOW.plusSeconds(2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("OTP is not pending");

        assertThat(challenge.getStatus()).isEqualTo(OtpStatus.VERIFIED);
        verify(hashService, times(1)).matches("123456", HASH);
        verify(repository, times(1)).save(challenge);
    }

    @Test
    void expiredChallengeNeverComparesEvenAValidOtp() {
        UUID id = UUID.randomUUID();
        OtpVerification challenge = challenge(5, NOW);
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));

        assertThat(service.verify(id, "123456", NOW)).isFalse();

        assertThat(challenge.getStatus()).isEqualTo(OtpStatus.EXPIRED);
        assertThat(challenge.getAttempts()).isZero();
        verify(hashService, never()).matches("123456", HASH);
        verify(repository).save(challenge);
    }

    @Test
    void attemptsImmediatelyBeforeLimitDoNotPermitMoreThanConfiguredTotal() {
        UUID id = UUID.randomUUID();
        OtpVerification challenge = challenge(3, NOW.plusSeconds(300));
        when(repository.findLockedById(id)).thenReturn(Optional.of(challenge));
        when(hashService.matches("111111", HASH)).thenReturn(false);

        assertThat(service.verify(id, "111111", NOW.plusSeconds(1))).isFalse();
        assertThat(service.verify(id, "111111", NOW.plusSeconds(2))).isFalse();
        assertThat(service.verify(id, "111111", NOW.plusSeconds(3))).isFalse();
        assertThatThrownBy(() -> service.verify(id, "111111", NOW.plusSeconds(4)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(challenge.getAttempts()).isEqualTo(3);
        verify(hashService, times(3)).matches("111111", HASH);
    }

    @Test
    void verificationRepositorySerializesConcurrentAttemptsWithWriteLock() throws Exception {
        Lock lock = OtpVerificationRepository.class
                .getMethod("findLockedById", UUID.class)
                .getAnnotation(Lock.class);

        assertThat(lock).isNotNull();
        assertThat(lock.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    private static OtpVerification challenge(int maxAttempts, Instant expiresAt) {
        return new OtpVerification(
                "966500000000", "LOGIN", HASH, expiresAt, "127.0.0.1", maxAttempts);
    }
}
