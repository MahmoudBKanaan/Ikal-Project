package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RefreshTokenHashServiceTest {

    private final RefreshTokenHashService service = new RefreshTokenHashService();

    @Test
    void producesDeterministicLowercaseSha256WithoutRetainingRawToken() {
        String rawToken = "high-entropy-refresh-token-value";

        String hash = service.hash(rawToken);

        assertThat(hash)
                .hasSize(64)
                .matches("[0-9a-f]{64}")
                .isEqualTo(service.hash(rawToken))
                .doesNotContain(rawToken);
        assertThat(service.hash(rawToken + "-different")).isNotEqualTo(hash);
    }

    @Test
    void rejectsMissingRawRefreshTokens() {
        assertThatThrownBy(() -> service.hash(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rawRefreshToken is required");
    }
}
