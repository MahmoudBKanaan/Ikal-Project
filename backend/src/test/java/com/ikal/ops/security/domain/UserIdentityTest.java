package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserIdentityTest {

    @Test
    void createsSkbIdentityAndNormalizesOptionalContactValues() {
        UUID userId = UUID.randomUUID();
        Instant linkedAt = Instant.parse("2026-07-13T10:00:00Z");
        UserIdentity identity = new UserIdentity(
                userId,
                LoginProvider.GOOGLE,
                " google-subject ",
                " user@example.com ",
                " +966500000000 ",
                false,
                linkedAt);

        assertThat(identity.getUserId()).isEqualTo(userId);
        assertThat(identity.getProvider()).isEqualTo(LoginProvider.GOOGLE);
        assertThat(identity.getProviderSubject()).isEqualTo("google-subject");
        assertThat(identity.getEmail()).isEqualTo("user@example.com");
        assertThat(identity.getPhone()).isEqualTo("+966500000000");
        assertThat(identity.isVerified()).isFalse();
        assertThat(identity.getLinkedAt()).isEqualTo(linkedAt);

        identity.markVerified();
        assertThat(identity.isVerified()).isTrue();
    }

    @Test
    void protectsRequiredIdentityFields() {
        UUID userId = UUID.randomUUID();
        Instant linkedAt = Instant.now();

        assertThatThrownBy(() -> new UserIdentity(
                        null, LoginProvider.GOOGLE, "subject", null, null, false, linkedAt))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userId is required");
        assertThatThrownBy(() -> new UserIdentity(
                        userId, null, "subject", null, null, false, linkedAt))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("provider is required");
        assertThatThrownBy(() -> new UserIdentity(
                        userId, LoginProvider.GOOGLE, " ", null, null, false, linkedAt))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerSubject is required");
    }

    @Test
    void mapsProviderAsAStringAndKeepsProtectedJpaConstructor() throws Exception {
        assertThat(UserIdentity.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(UserIdentity.class.getAnnotation(Table.class).name()).isEqualTo("user_identities");
        Constructor<UserIdentity> constructor = UserIdentity.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        Enumerated enumerated = UserIdentity.class.getDeclaredField("provider").getAnnotation(Enumerated.class);
        assertThat(enumerated).isNotNull();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
        assertThat(AppUser.class.getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .doesNotContain("identityProviderSubject");
    }
}
