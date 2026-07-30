package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

    private static final String HASH = "a".repeat(64);

    @Test
    void tracksUseRotationAndRevocationWithoutRawTokenMaterial() {
        Instant issuedAt = Instant.parse("2026-07-13T10:00:00Z");
        RefreshToken token =
                new RefreshToken(UUID.randomUUID(), HASH, UUID.randomUUID(), issuedAt, issuedAt.plusSeconds(3600));

        assertThat(token.isUsableAt(issuedAt)).isTrue();
        token.markUsed(issuedAt.plusSeconds(60));
        assertThat(token.getLastUsedAt()).isEqualTo(issuedAt.plusSeconds(60));

        UUID replacementId = UUID.randomUUID();
        token.rotate(replacementId, issuedAt.plusSeconds(120));
        assertThat(token.getRevokedAt()).isEqualTo(issuedAt.plusSeconds(120));
        assertThat(token.getRevocationReason()).isEqualTo("ROTATED");
        assertThat(token.getReplacedByTokenId()).isEqualTo(replacementId);
        assertThat(token.isUsableAt(issuedAt.plusSeconds(121))).isFalse();
    }

    @Test
    void acceptsOnlySha256HashesAndValidExpiryRanges() {
        Instant issuedAt = Instant.now();
        UUID userId = UUID.randomUUID();
        UUID familyId = UUID.randomUUID();

        assertThatThrownBy(() -> new RefreshToken(userId, "raw-refresh-token", familyId, issuedAt, issuedAt.plusSeconds(60)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tokenHash must be a SHA-256 hexadecimal hash");
        assertThatThrownBy(() -> new RefreshToken(userId, HASH, familyId, issuedAt, issuedAt))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("expiresAt must be after issuedAt");
    }

    @Test
    void neverExposesRefreshTokenFieldsThroughUserResponses() {
        assertThat(com.ikal.ops.security.dto.UserResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("refreshToken", "tokenHash", "rawToken");
        assertThat(RefreshToken.class.getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .doesNotContain("token", "rawToken", "refreshToken");
    }
}
