package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MfaEnrollmentTest {
    private static final Instant ENROLLED = Instant.parse("2026-07-13T20:00:00Z");

    @Test
    void supportsPendingActiveAndRevokedLifecycle() {
        MfaEnrollment enrollment = new MfaEnrollment(
                UUID.randomUUID(), MfaMethod.TOTP, "secret://mfa/user/totp", ENROLLED);
        assertThat(enrollment.getStatus()).isEqualTo(MfaEnrollmentStatus.PENDING);

        enrollment.activate(ENROLLED.plusSeconds(30));
        assertThat(enrollment.getStatus()).isEqualTo(MfaEnrollmentStatus.ACTIVE);
        assertThat(enrollment.getVerifiedAt()).isEqualTo(ENROLLED.plusSeconds(30));

        enrollment.revoke(ENROLLED.plusSeconds(60));
        assertThat(enrollment.getStatus()).isEqualTo(MfaEnrollmentStatus.REVOKED);
        assertThat(enrollment.getRevokedAt()).isEqualTo(ENROLLED.plusSeconds(60));
    }

    @Test
    void rejectsRawSecretMaterialAndInvalidTransitions() {
        assertThatThrownBy(() -> new MfaEnrollment(
                        UUID.randomUUID(), MfaMethod.TOTP, "raw-totp-secret", ENROLLED))
                .isInstanceOf(IllegalArgumentException.class);

        MfaEnrollment enrollment = new MfaEnrollment(
                UUID.randomUUID(), MfaMethod.WEBAUTHN, "secret://mfa/user/webauthn", ENROLLED);
        enrollment.revoke(ENROLLED.plusSeconds(1));
        assertThatThrownBy(() -> enrollment.activate(ENROLLED.plusSeconds(2)))
                .isInstanceOf(IllegalStateException.class);
    }
}
