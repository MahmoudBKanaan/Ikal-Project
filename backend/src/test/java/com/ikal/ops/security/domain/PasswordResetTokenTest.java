package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PasswordResetTokenTest {

    private static final String HASH = "e".repeat(64);

    @Test
    void transitionsFromPendingToUsedExactlyOnce() {
        Instant issuedAt = Instant.parse("2026-07-13T10:00:00Z");
        PasswordResetToken token = new PasswordResetToken(
                UUID.randomUUID(), HASH, issuedAt, issuedAt.plusSeconds(900), "127.0.0.1");

        assertThat(token.getStatus()).isEqualTo(PasswordResetTokenStatus.PENDING);
        assertThat(token.isUsableAt(issuedAt)).isTrue();
        token.use(issuedAt.plusSeconds(60));
        assertThat(token.getStatus()).isEqualTo(PasswordResetTokenStatus.USED);
        assertThat(token.getUsedAt()).isEqualTo(issuedAt.plusSeconds(60));
        assertThat(token.isUsableAt(issuedAt.plusSeconds(61))).isFalse();
        assertThatThrownBy(() -> token.use(issuedAt.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Password reset token is not pending");
    }

    @Test
    void supportsExpirationAndRevocationAsTerminalStates() {
        Instant issuedAt = Instant.parse("2026-07-13T10:00:00Z");
        PasswordResetToken expired = new PasswordResetToken(
                UUID.randomUUID(), HASH, issuedAt, issuedAt.plusSeconds(60), null);
        expired.expire(issuedAt.plusSeconds(60));
        assertThat(expired.getStatus()).isEqualTo(PasswordResetTokenStatus.EXPIRED);
        assertThat(expired.isUsableAt(issuedAt.plusSeconds(60))).isFalse();

        PasswordResetToken revoked = new PasswordResetToken(
                UUID.randomUUID(), "f".repeat(64), issuedAt, issuedAt.plusSeconds(60), null);
        revoked.revoke(issuedAt.plusSeconds(10));
        assertThat(revoked.getStatus()).isEqualTo(PasswordResetTokenStatus.REVOKED);
        assertThat(revoked.getRevokedAt()).isEqualTo(issuedAt.plusSeconds(10));
        assertThatThrownBy(() -> revoked.use(issuedAt.plusSeconds(20)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Password reset token is not pending");
    }

    @Test
    void rejectsRawTokenValuesAndInvalidExpiry() {
        Instant issuedAt = Instant.now();
        UUID userId = UUID.randomUUID();
        assertThatThrownBy(() -> new PasswordResetToken(
                        userId, "raw-reset-token", issuedAt, issuedAt.plusSeconds(60), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tokenHash must be a SHA-256 hexadecimal hash");
        assertThatThrownBy(() -> new PasswordResetToken(userId, HASH, issuedAt, issuedAt, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("expiresAt must be after issuedAt");
        assertThat(com.ikal.ops.security.dto.UserResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("passwordResetToken", "resetToken", "tokenHash");
    }
}
