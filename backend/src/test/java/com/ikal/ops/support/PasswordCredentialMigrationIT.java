package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class PasswordCredentialMigrationIT extends BaseIntegrationTest {

    @Test
    void migrationCreatesOneHashedCredentialPerUserAndRejectsBlankHashes() throws Exception {
        String databaseName = "ikal_password_credential_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID userId = insertUser(statement);
            statement.execute(
                    """
                    INSERT INTO password_credentials (user_id, password_hash, changed_at, force_reset)
                    VALUES ('%s', '$argon2id$test-hash', now(), true)
                    """.formatted(userId));

            try (ResultSet credential = statement.executeQuery(
                    "SELECT password_hash, changed_at, force_reset FROM password_credentials WHERE user_id = '"
                            + userId + "'")) {
                assertThat(credential.next()).isTrue();
                assertThat(credential.getString("password_hash")).isEqualTo("$argon2id$test-hash");
                assertThat(credential.getObject("changed_at")).isNotNull();
                assertThat(credential.getBoolean("force_reset")).isTrue();
            }

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO password_credentials (user_id, password_hash, changed_at)
                            VALUES ('%s', '   ', now())
                            """.formatted(insertUser(statement))))
                    .hasMessageMatching("(?s).*(ck_password_credentials_password_hash_not_blank|"
                            + "ck_password_credentials_password_hash_encoded).*");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO password_credentials (user_id, password_hash, changed_at)
                            VALUES ('%s', 'plaintext-password', now())
                            """.formatted(insertUser(statement))))
                    .hasMessageContaining("ck_password_credentials_password_hash_encoded");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO password_credentials (user_id, password_hash, changed_at)
                            VALUES ('%s', '$argon2id$duplicate', now())
                            """.formatted(userId)))
                    .hasMessageContaining("password_credentials_pkey");
        }
    }

    private static UUID insertUser(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                INSERT INTO app_users (ikal_company_id, email, display_name, user_type, status, mfa_enabled)
                VALUES (
                    '00000000-0000-0000-0000-000000000001',
                    'credential-%s@example.com', 'Credential User', 'INTERNAL', 'ACTIVE', false
                ) RETURNING id
                """.formatted(UUID.randomUUID()))) {
            assertThat(result.next()).isTrue();
            return result.getObject("id", UUID.class);
        }
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}
