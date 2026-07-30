package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class IntegrationSecretPersistenceBoundaryTest {
    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V111__create_integration_accounts.sql");

    @Test
    void integrationSchemaContainsReferenceColumnOnly() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(sql)
                .contains("credential_secret_ref varchar(512) not null")
                .doesNotContain("password varchar", "api_key varchar", "access_token varchar",
                        "refresh_token varchar", "client_secret varchar", "secret_value varchar",
                        "credential_value varchar");
    }

    @Test
    void schemaRequiresExternalSecretStoreReferenceScheme() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("credential_secret_ref ~ '^secret://[^[:space:]]+$'")
                .contains("ck_integration_accounts_secret_ref");
    }
}
