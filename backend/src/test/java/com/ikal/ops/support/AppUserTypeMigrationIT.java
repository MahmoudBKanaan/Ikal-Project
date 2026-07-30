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

class AppUserTypeMigrationIT extends BaseIntegrationTest {

    @Test
    void migrationBackfillsExistingUsersAndEnforcesSkbUserTypes() throws Exception {
        String databaseName = "ikal_app_user_type_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("47"))
                .load()
                .migrate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute(
                    """
                    INSERT INTO app_users (
                        identity_provider_subject, email, display_name, status, mfa_enabled, ikal_company_id
                    ) VALUES (
                        'idp|existing', 'existing@example.com', 'Existing User', 'ACTIVE', false,
                        '00000000-0000-0000-0000-000000000001'
                    )
                    """);
        }

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("48"))
                .load()
                .migrate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet existing = statement.executeQuery(
                    "SELECT user_type FROM app_users WHERE identity_provider_subject = 'idp|existing'")) {
                assertThat(existing.next()).isTrue();
                assertThat(existing.getString("user_type")).isEqualTo("INTERNAL");
            }

            for (String userType : new String[] {"CUSTOMER", "EMPLOYEE", "APPLICANT", "SYSTEM"}) {
                statement.execute(
                        """
                        INSERT INTO app_users (
                            identity_provider_subject, email, display_name, user_type,
                            status, mfa_enabled, ikal_company_id
                        ) VALUES (
                            'idp|%1$s', '%1$s@example.com', '%1$s User', '%1$s',
                            'ACTIVE', false, '00000000-0000-0000-0000-000000000001'
                        )
                        """.formatted(userType));
            }

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO app_users (
                                identity_provider_subject, email, display_name, user_type,
                                status, mfa_enabled, ikal_company_id
                            ) VALUES (
                                'idp|invalid', 'invalid@example.com', 'Invalid User', 'PARTNER',
                                'ACTIVE', false, '00000000-0000-0000-0000-000000000001'
                            )
                            """))
                    .hasMessageContaining("ck_app_users_user_type_valid");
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
