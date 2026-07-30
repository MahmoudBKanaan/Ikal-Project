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

class PasswordResetTokenMigrationIT extends BaseIntegrationTest {

    @Test
    void migrationEnforcesHashedOneTimeResetTokenLifecycle() throws Exception {
        String databaseName = "ikal_password_reset_" + UUID.randomUUID().toString().replace("-", "");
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
                    INSERT INTO password_reset_tokens (
                        user_id, token_hash, issued_at, expires_at, status
                    ) VALUES ('%s', '%s', now(), now() + interval '15 minutes', 'PENDING')
                    """.formatted(userId, "a".repeat(64)));

            assertThat(columnExists(statement, "password_reset_tokens", "token")).isFalse();
            assertThat(columnExists(statement, "password_reset_tokens", "raw_token")).isFalse();
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO password_reset_tokens (
                                user_id, token_hash, issued_at, expires_at, status
                            ) VALUES ('%s', 'raw-token', now(), now() + interval '15 minutes', 'PENDING')
                            """.formatted(userId)))
                    .hasMessageContaining("ck_password_reset_tokens_hash_sha256");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO password_reset_tokens (
                                user_id, token_hash, issued_at, expires_at, status
                            ) VALUES ('%s', '%s', now(), now() + interval '15 minutes', 'USED')
                            """.formatted(userId, "b".repeat(64))))
                    .hasMessageContaining("ck_password_reset_tokens_lifecycle_consistent");
        }
    }

    private static UUID insertUser(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                INSERT INTO app_users (ikal_company_id, email, display_name, user_type, status, mfa_enabled)
                VALUES (
                    '00000000-0000-0000-0000-000000000001',
                    'reset-%s@example.com', 'Reset User', 'INTERNAL', 'ACTIVE', false
                ) RETURNING id
                """.formatted(UUID.randomUUID()))) {
            assertThat(result.next()).isTrue();
            return result.getObject("id", UUID.class);
        }
    }

    private static boolean columnExists(Statement statement, String table, String column) throws Exception {
        try (ResultSet result = statement.executeQuery(
                "SELECT count(*) FROM information_schema.columns WHERE table_schema = 'public'"
                        + " AND table_name = '" + table + "' AND column_name = '" + column + "'")) {
            assertThat(result.next()).isTrue();
            return result.getLong(1) == 1L;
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
