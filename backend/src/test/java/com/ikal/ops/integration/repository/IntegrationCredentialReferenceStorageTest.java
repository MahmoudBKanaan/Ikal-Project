package com.ikal.ops.integration.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class IntegrationCredentialReferenceStorageTest {
    @Test
    void schemaStoresOnlyAConstrainedExternalSecretReference() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/db/migration/V111__create_integration_accounts.sql"),
                StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("credential_secret_ref VARCHAR(512) NOT NULL")
                .contains("credential_secret_ref ~ '^secret://[^[:space:]]+$'")
                .doesNotContain(" password ", " api_key ", " access_token ",
                        " refresh_token ", " client_secret ", " secret_value ");
    }
}
