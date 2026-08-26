package com.ikal.ops.integration.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ThirdPartySecretPlaintextProhibitionTest {
    @Test
    void rejectsCommonPlaintextThirdPartyCredentialShapes() {
        assertRejected("third-party-password");
        assertRejected("sk_live_123456789");
        assertRejected("Bearer eyJhbGciOiJIUzI1NiJ9.payload.signature");
        assertRejected("client-secret=actual-value");
        assertRejected("secret://");
    }

    @Test
    void serializedIntegrationAccountContainsNeitherSecretNorSecretReference() throws Exception {
        String reference = "secret://vault/integrations/provider/account-1";
        IntegrationAccount account = new IntegrationAccount(UUID.randomUUID(), UUID.randomUUID(), null, null,
                "external-1", "Provider account", reference);

        String json = new ObjectMapper().writeValueAsString(account);

        assertThat(json)
                .doesNotContain(reference)
                .doesNotContain("credentialSecretRef", "password", "apiKey", "accessToken",
                        "clientSecret");
    }

    @Test
    void integrationAccountModelHasNoPlaintextCredentialFields() {
        assertThat(Arrays.stream(IntegrationAccount.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName).toList())
                .contains("credentialSecretRef")
                .doesNotContain("password", "apiKey", "accessToken", "refreshToken",
                        "clientSecret", "credentialValue", "secretValue");
    }

    private static void assertRejected(String credential) {
        assertThatThrownBy(() -> new IntegrationAccount(UUID.randomUUID(), UUID.randomUUID(), null, null,
                "external-1", "Provider account", credential))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("credentialSecretRef must be an external secret reference");
    }
}
