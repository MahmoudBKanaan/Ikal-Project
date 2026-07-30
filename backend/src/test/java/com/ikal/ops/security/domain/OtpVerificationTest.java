package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class OtpVerificationTest {

    @Test
    void createsPendingChallengeAndVerifiesBeforeExpiry() {
        Instant now = Instant.parse("2026-07-13T10:00:00Z");
        OtpVerification otp = new OtpVerification(
                " +966500000000 ", "LOGIN", " $argon2id$otp-hash ", now.plusSeconds(300), " 127.0.0.1 ");

        assertThat(otp.getPhone()).isEqualTo("+966500000000");
        assertThat(otp.getPurpose()).isEqualTo("LOGIN");
        assertThat(otp.getOtpHash()).isEqualTo("$argon2id$otp-hash");
        assertThat(otp.getAttempts()).isZero();
        assertThat(otp.getMaxAttempts()).isEqualTo(OtpVerification.DEFAULT_MAX_ATTEMPTS);
        assertThat(otp.getStatus()).isEqualTo(OtpStatus.PENDING);
        assertThat(otp.isPending()).isTrue();
        assertThat(otp.isTerminal()).isFalse();
        assertThat(otp.getIpAddress()).isEqualTo("127.0.0.1");

        otp.verify(now.plusSeconds(60));
        assertThat(otp.getStatus()).isEqualTo(OtpStatus.VERIFIED);
        assertThat(otp.isPending()).isFalse();
        assertThat(otp.isTerminal()).isTrue();
        assertThatThrownBy(() -> otp.verify(now.plusSeconds(61)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("OTP is not pending");
    }

    @Test
    void locksAtAttemptLimitAndExpiresAtBoundary() {
        Instant now = Instant.parse("2026-07-13T10:00:00Z");
        OtpVerification locked =
                new OtpVerification("+966500000001", "REGISTER", "$argon2id$hash", now.plusSeconds(60), null, 2);
        locked.recordFailedAttempt();
        locked.recordFailedAttempt();
        assertThat(locked.getAttempts()).isEqualTo(2);
        assertThat(locked.getStatus()).isEqualTo(OtpStatus.LOCKED);
        assertThat(locked.isTerminal()).isTrue();
        assertThatThrownBy(locked::recordFailedAttempt)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("OTP is not pending");

        OtpVerification expired =
                new OtpVerification("+966500000002", "PHONE_VERIFY", "$argon2id$hash", now, null);
        assertThat(expired.isExpiredAt(now.minusNanos(1))).isFalse();
        assertThat(expired.isExpiredAt(now)).isTrue();
        assertThatThrownBy(() -> expired.verify(now))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("OTP has expired");
        assertThat(expired.getStatus()).isEqualTo(OtpStatus.EXPIRED);
        assertThat(expired.isTerminal()).isTrue();
    }

    @Test
    void acceptsOnlySkbPurposesAndRequiredHashedFields() {
        Instant expiresAt = Instant.now().plusSeconds(300);
        assertThat(OtpVerification.ALLOWED_PURPOSES)
                .containsExactlyInAnyOrder("LOGIN", "REGISTER", "PASSWORD_RESET", "PHONE_VERIFY");
        assertThatThrownBy(() -> new OtpVerification("+966500000000", "TRANSFER", "$argon2id$hash", expiresAt, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("unsupported OTP purpose");
        assertThatThrownBy(() -> new OtpVerification("+966500000000", "LOGIN", " ", expiresAt, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("otpHash is required");
        assertThatThrownBy(() -> new OtpVerification("+966500000000", "LOGIN", "123456", expiresAt, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("otpHash must use an approved encoded hash format");
    }

    @Test
    void definesStableOtpStatuses() {
        assertThat(OtpStatus.values())
                .containsExactly(OtpStatus.PENDING, OtpStatus.VERIFIED, OtpStatus.EXPIRED, OtpStatus.LOCKED);
        assertThat(com.ikal.ops.security.dto.UserResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("otpHash", "otpVerification");
    }
}
