package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PasswordHashServiceTest {

    private final PasswordHashService service = new PasswordHashService();

    @Test
    void hashesWithSaltedBcryptAndVerifiesWithoutRecoveringPlaintext() {
        String rawPassword = "Correct-Horse-Battery-Staple-42!";

        String firstHash = service.hash(rawPassword);
        String secondHash = service.hash(rawPassword);

        assertThat(firstHash).startsWith("$2").isNotEqualTo(rawPassword);
        assertThat(secondHash).startsWith("$2").isNotEqualTo(firstHash);
        assertThat(service.matches(rawPassword, firstHash)).isTrue();
        assertThat(service.matches("wrong-password", firstHash)).isFalse();
        assertThat(service.needsRehash(firstHash)).isFalse();
    }

    @Test
    void rejectsBlankRawPasswordsAndMissingHashes() {
        assertThatThrownBy(() -> service.hash(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rawPassword is required");
        assertThatThrownBy(() -> service.matches(" ", "$2a$12$01234567890123456789012345678901234567890123456789012"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rawPassword is required");
        assertThat(service.matches("password", null)).isFalse();
        assertThat(service.needsRehash(null)).isTrue();
        assertThat(service.matches("password", "$argon2id$legacy-hash")).isFalse();
        assertThat(service.needsRehash("$argon2id$legacy-hash")).isTrue();
    }
}
