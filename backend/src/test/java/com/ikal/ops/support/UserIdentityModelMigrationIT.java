package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

class UserIdentityModelMigrationIT extends BaseIntegrationTest {

    @Test
    void migrationMovesLegacySubjectsAndSupportsMultipleProviderIdentities() throws Exception {
        String databaseName = "ikal_user_identity_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("48"))
                .load()
                .migrate();

        UUID userId;
        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement();
                ResultSet inserted = statement.executeQuery(
                        """
                        INSERT INTO app_users (
                            identity_provider_subject, email, phone, display_name, user_type,
                            status, mfa_enabled, ikal_company_id
                        ) VALUES (
                            'legacy-subject', 'legacy@example.com', '+966500000000', 'Legacy User',
                            'INTERNAL', 'ACTIVE', false,
                            '00000000-0000-0000-0000-000000000001'
                        ) RETURNING id
                        """)) {
            assertThat(inserted.next()).isTrue();
            userId = inserted.getObject("id", UUID.class);
        }

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(columnExists(statement, "app_users", "identity_provider_subject")).isFalse();
            try (ResultSet migrated = statement.executeQuery(
                    """
                    SELECT provider, provider_subject, email, phone, verified, linked_at
                    FROM user_identities
                    WHERE user_id = '%s'
                    """.formatted(userId))) {
                assertThat(migrated.next()).isTrue();
                assertThat(migrated.getString("provider")).isEqualTo("LOCAL_PASSWORD");
                assertThat(migrated.getString("provider_subject")).isEqualTo("legacy-subject");
                assertThat(migrated.getString("email")).isEqualTo("legacy@example.com");
                assertThat(migrated.getString("phone")).isEqualTo("+966500000000");
                assertThat(migrated.getBoolean("verified")).isTrue();
                assertThat(migrated.getObject("linked_at")).isNotNull();
                assertThat(migrated.next()).isFalse();
            }

            statement.execute(
                    """
                    INSERT INTO user_identities (user_id, provider, provider_subject, verified)
                    VALUES ('%s', 'GOOGLE', 'google-subject', true)
                    """.formatted(userId));
            statement.execute(
                    """
                    INSERT INTO user_identities (user_id, provider, provider_subject, verified)
                    VALUES ('%s', 'APPLE', 'google-subject', true)
                    """.formatted(userId));
            assertThat(count(statement, "SELECT count(*) FROM user_identities WHERE user_id = '" + userId + "'"))
                    .isEqualTo(3L);

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO user_identities (user_id, provider, provider_subject, verified)
                            VALUES ('%s', 'GOOGLE', 'google-subject', true)
                            """.formatted(userId)))
                    .hasMessageContaining("uq_user_identities_provider_subject");
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO user_identities (user_id, provider, provider_subject, verified)
                            VALUES ('%s', 'OIDC', 'other-subject', true)
                            """.formatted(userId)))
                    .hasMessageContaining("ck_user_identities_provider_valid");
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
