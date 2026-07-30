package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AppUserLoginLockTest {
    @Test
    void locksAtThresholdAndSuccessfulLoginClearsRiskState() {
        AppUser user = new AppUser(UUID.randomUUID(), "user@example.com", "User", UserType.INTERNAL);
        Instant now = Instant.parse("2026-07-13T21:00:00Z");

        for (int attempt = 1; attempt < 5; attempt++) {
            assertThat(user.recordFailedLogin(now, 5, Duration.ofMinutes(30))).isFalse();
        }
        assertThat(user.recordFailedLogin(now, 5, Duration.ofMinutes(30))).isTrue();
        assertThat(user.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(user.getLoginLockedUntil()).isEqualTo(now.plus(Duration.ofMinutes(30)));
        assertThat(user.isLoginLockedAt(now.plusSeconds(1))).isTrue();
        assertThat(user.isLoginLockedAt(now.plus(Duration.ofMinutes(30)))).isFalse();

        user.recordLogin(now.plus(Duration.ofMinutes(31)));
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLoginLockedUntil()).isNull();
    }
}
