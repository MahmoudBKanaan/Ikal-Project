package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.Test;

/**
 * Verifies that integration tests execute against the PostgreSQL version and
 * database features required by the SKB rather than an in-memory substitute.
 */
class PostgresTestcontainersIT extends BaseIntegrationTest {

    @Test
    void startsPostgres16WithTheIsolatedTestDatabaseAndUser() throws Exception {
        try (Connection connection = connection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SELECT current_database(), current_user, "
                                + "current_setting('server_version_num')::integer")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isEqualTo("ikal_ops_test");
            assertThat(result.getString(2)).isEqualTo("ikal");
            assertThat(result.getInt(3)).isBetween(160000, 169999);
            assertThat(result.next()).isFalse();
        }
    }

    @Test
    void supportsRequiredPostgresTypesAndRollsBackTestData() throws Exception {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TEMPORARY TABLE testcontainers_postgres_probe (
                        id UUID PRIMARY KEY,
                        payload JSONB NOT NULL
                    )
                    """);

            connection.setAutoCommit(false);
            statement.executeUpdate("""
                    INSERT INTO testcontainers_postgres_probe (id, payload)
                    VALUES ('6f9619ff-8b86-d011-b42d-00cf4fc964ff',
                            '{"source":"testcontainers","valid":true}'::jsonb)
                    """);

            try (ResultSet result = statement.executeQuery("""
                    SELECT payload ->> 'source', (payload ->> 'valid')::boolean
                    FROM testcontainers_postgres_probe
                    """)) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString(1)).isEqualTo("testcontainers");
                assertThat(result.getBoolean(2)).isTrue();
            }

            connection.rollback();

            try (ResultSet result = statement.executeQuery(
                    "SELECT COUNT(*) FROM testcontainers_postgres_probe")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getLong(1)).isZero();
            }
        }
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection(postgresJdbcUrl(), postgresUsername(), postgresPassword());
    }
}
