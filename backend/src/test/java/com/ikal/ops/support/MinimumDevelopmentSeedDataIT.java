package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class MinimumDevelopmentSeedDataIT extends BaseIntegrationTest {

    private static final List<String> OPERATIONAL_TABLES_THAT_MUST_START_EMPTY = List.of(
            "app_users",
            "user_identities",
            "password_credentials",
            "otp_verifications",
            "refresh_tokens",
            "password_reset_tokens",
            "customers",
            "mfa_enrollments",
            "user_roles",
            "user_access_scopes",
            "legal_entities",
            "legal_entity_certificates",
            "departments",
            "cost_centers",
            "outlets",
            "kitchens",
            "brand_kitchens",
            "file_assets",
            "audit_events",
            "security_events");

    @Test
    void fullMigrationChainSeedsOnlyMinimumBootstrapData() throws Exception {
        String databaseName = "ikal_minimum_dev_seed_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway flyway = Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
        flyway.validate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(rowCount(statement, "ikal_companies")).isEqualTo(1L);
            assertThat(rowCount(statement, "brands")).isEqualTo(4L);
            assertThat(rowCount(statement, "roles")).isEqualTo(2L);
            assertThat(rowCount(statement, "permissions")).isPositive();
            assertThat(rowCount(statement, "role_permissions")).isPositive();
            assertThat(rowCount(statement, "access_scopes")).isEqualTo(1L);
            assertThat(rowCount(statement, "sales_channels")).isEqualTo(7L);

            for (String table : OPERATIONAL_TABLES_THAT_MUST_START_EMPTY) {
                assertThat(rowCount(statement, table))
                        .as("Shared migrations must not seed local/dev scenario records into %s", table)
                        .isZero();
            }
        }
    }

    private static long rowCount(Statement statement, String table) throws Exception {
        try (ResultSet result = statement.executeQuery("SELECT count(*) FROM " + table)) {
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
