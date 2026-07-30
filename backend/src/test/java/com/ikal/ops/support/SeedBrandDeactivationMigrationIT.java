package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class SeedBrandDeactivationMigrationIT extends BaseIntegrationTest {

    private static final UUID SH_HALA_ID = UUID.fromString("00000000-0000-0000-0000-000000000101");

    @Test
    void seededBrandCanBeDeactivatedAndReactivatedWithoutDeletion() throws Exception {
        String databaseName = "ikal_seed_brand_lifecycle_" + UUID.randomUUID().toString().replace("-", "");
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
            assertBrandState(statement, "ACTIVE", 0L);

            assertThat(statement.executeUpdate(
                            """
                            UPDATE brands
                            SET status = 'INACTIVE', updated_at = now(), version = version + 1
                            WHERE id = '00000000-0000-0000-0000-000000000101'
                              AND status = 'ACTIVE'
                            """))
                    .isEqualTo(1);
            assertBrandState(statement, "INACTIVE", 1L);

            assertThat(statement.executeUpdate(
                            """
                            UPDATE brands
                            SET status = 'ACTIVE', updated_at = now(), version = version + 1
                            WHERE id = '00000000-0000-0000-0000-000000000101'
                              AND status = 'INACTIVE'
                            """))
                    .isEqualTo(1);
            assertBrandState(statement, "ACTIVE", 2L);
        }
    }

    private static void assertBrandState(Statement statement, String expectedStatus, long expectedVersion)
            throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                SELECT id, brand_code, status, deleted_at, deleted_by, version
                FROM brands
                WHERE id = '00000000-0000-0000-0000-000000000101'
                """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getObject("id", UUID.class)).isEqualTo(SH_HALA_ID);
            assertThat(result.getString("brand_code")).isEqualTo("SHHALA");
            assertThat(result.getString("status")).isEqualTo(expectedStatus);
            assertThat(result.getObject("deleted_at")).isNull();
            assertThat(result.getObject("deleted_by")).isNull();
            assertThat(result.getLong("version")).isEqualTo(expectedVersion);
            assertThat(result.next()).isFalse();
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
