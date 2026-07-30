package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.Test;

class PostgresUtf8EncodingIT extends PostgresTestcontainersSupport {

    @Test
    void postgresDatabaseAndClientConnectionUseUtf8() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertSetting(statement, "server_encoding", "UTF8");
            assertSetting(statement, "client_encoding", "UTF8");

            try (ResultSet result = statement.executeQuery(
                    "SELECT pg_encoding_to_char(encoding) FROM pg_database WHERE datname = current_database()")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString(1)).isEqualTo("UTF8");
                assertThat(result.next()).isFalse();
            }
        }
    }

    private static void assertSetting(Statement statement, String setting, String expected) throws Exception {
        try (ResultSet result = statement.executeQuery("SHOW " + setting)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isEqualTo(expected);
            assertThat(result.next()).isFalse();
        }
    }
}
