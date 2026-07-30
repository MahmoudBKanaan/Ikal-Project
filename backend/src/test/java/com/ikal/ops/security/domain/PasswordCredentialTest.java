package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PasswordCredentialTest {

    @Test
    void createsAndRotatesHashedCredential() {
        UUID userId = UUID.randomUUID();
        Instant initialChange = Instant.parse("2026-07-13T10:00:00Z");
        PasswordCredential credential =
                new PasswordCredential(userId, " $argon2id$initial-hash ", initialChange, true);

        assertThat(credential.getUserId()).isEqualTo(userId);
        assertThat(credential.getPasswordHash()).isEqualTo("$argon2id$initial-hash");
        assertThat(credential.getChangedAt()).isEqualTo(initialChange);
        assertThat(credential.isForceReset()).isTrue();

        Instant rotatedAt = initialChange.plusSeconds(3600);
        credential.changePasswordHash("$argon2id$rotated-hash", rotatedAt, false);
        assertThat(credential.getPasswordHash()).isEqualTo("$argon2id$rotated-hash");
        assertThat(credential.getChangedAt()).isEqualTo(rotatedAt);
        assertThat(credential.isForceReset()).isFalse();

        credential.requireReset();
        assertThat(credential.isForceReset()).isTrue();
        credential.clearForceReset();
        assertThat(credential.isForceReset()).isFalse();
    }

    @Test
    void rejectsMissingCredentialFields() {
        UUID userId = UUID.randomUUID();
        Instant changedAt = Instant.now();

        assertThatThrownBy(() -> new PasswordCredential(null, "$argon2id$hash", changedAt, false))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userId is required");
        assertThatThrownBy(() -> new PasswordCredential(userId, " ", changedAt, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("passwordHash is required");
        assertThatThrownBy(() -> new PasswordCredential(userId, "$argon2id$hash", null, false))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("changedAt is required");
        assertThatThrownBy(() -> new PasswordCredential(userId, "plaintext-password", changedAt, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("passwordHash must use an approved encoded hash format");
    }

    @Test
    void followsJpaEntityConventionsWithoutBeingExposedByUserResponse() throws Exception {
        assertThat(PasswordCredential.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(PasswordCredential.class.getAnnotation(Table.class).name()).isEqualTo("password_credentials");
        Constructor<PasswordCredential> constructor = PasswordCredential.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertThat(com.ikal.ops.security.dto.UserResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("passwordHash", "passwordCredential");
    }
}
