package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class PasswordResetTokenGeneratorTest {
    @Test
    void generatesDistinctUrlSafe256BitTokens() {
        PasswordResetTokenGenerator generator = new PasswordResetTokenGenerator();
        String first = generator.generate();
        String second = generator.generate();

        assertThat(first).isNotEqualTo(second).matches("^[A-Za-z0-9_-]{43}$");
        assertThat(Base64.getUrlDecoder().decode(first)).hasSize(32);
    }
}
