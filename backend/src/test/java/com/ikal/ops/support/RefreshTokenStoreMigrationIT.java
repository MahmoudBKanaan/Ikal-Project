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

class RefreshTokenStoreMigrationIT extends BaseIntegrationTest {

    @Test
    void migrationStoresOnlyHashesAndEnforcesRotationMetadata() throws Exception {
        String databaseName = "ikal_refresh_tokens_" + UUID.randomUUID().toString().replace("-", "");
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
            String hash = "b".repeat(64);
            statement.execute(
                    """
                    INSERT INTO refresh_tokens (
                        user_id, token_hash, token_family_id, issued_at, expires_at
                    ) VALUES ('%s', '%s', '%s', now(), now() + interval '30 days')
                    """.formatted(userId, hash, UUID.randomUUID()));

            assertThat(columnExists(statement, "refresh_tokens", "token")).isFalse();
            assertThat(columnExists(statement, "refresh_tokens", "raw_token")).isFalse();
            assertThat(count(statement, "SELECT count(*) FROM refresh_tokens WHERE token_hash = '" + hash + "'"))
                    .isEqualTo(1L);

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO refresh_tokens (
                                user_id, token_hash, token_family_id, issued_at, expires_at
                            ) VALUES ('%s', 'raw-token', '%s', now(), now() + interval '1 day')
                            """.formatted(userId, UUID.randomUUID())))
                    .hasMessageContaining("ck_refresh_tokens_token_hash_sha256");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO refresh_tokens (
                                user_id, token_hash, token_family_id, issued_at, expires_at,
                                revoked_at, revocation_reason
                            ) VALUES ('%s', '%s', '%s', now(), now() + interval '1 day', now(), NULL)
                            """.formatted(userId, "c".repeat(64), UUID.randomUUID())))
                    .hasMessageContaining("ck_refresh_tokens_revocation_reason_required");
        }
    }

    private static UUID insertUser(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                INSERT INTO app_users (ikal_company_id, email, display_name, user_type, status, mfa_enabled)
                VALUES (
                    '00000000-0000-0000-0000-000000000001',
                    'refresh-%s@example.com', 'Refresh User', 'INTERNAL', 'ACTIVE', false
                ) RETURNING id
                """.formatted(UUID.randomUUID()))) {
            assertThat(result.next()).isTrue();
            return result.getObject("id", UUID.class);
        }
    }

    private static boolean columnExists(Statement statement, String table, String column) throws Exception {
        return count(statement,
                        "SELECT count(*) FROM information_schema.columns WHERE table_schema = 'public'"
                                + " AND table_name = '" + table + "' AND column_name = '" + column + "'")
                == 1L;
    }

    private static long count(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getLong(1);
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
