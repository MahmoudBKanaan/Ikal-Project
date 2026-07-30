package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OtpHashServiceTest {

    private final OtpHashService service = new OtpHashService();

    @Test
    void storesOtpAsSaltedBcryptAndMatchesSecurely() {
        String firstHash = service.hash("123456");
        String secondHash = service.hash("123456");
        assertThat(firstHash).startsWith("$2").doesNotContain("123456");
        assertThat(secondHash).startsWith("$2").isNotEqualTo(firstHash);
        assertThat(service.matches("123456", firstHash)).isTrue();
        assertThat(service.matches("654321", firstHash)).isFalse();
    }

    @Test
    void rejectsBlankOtpAndUnknownEncoding() {
        assertThatThrownBy(() -> service.hash(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rawOtp is required");
        assertThat(service.matches("123456", "123456")).isFalse();
        assertThat(service.matches("123456", null)).isFalse();
    }
}
