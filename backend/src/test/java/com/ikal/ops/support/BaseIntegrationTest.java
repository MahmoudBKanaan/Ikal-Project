package com.ikal.ops.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import org.junit.jupiter.api.Tag;
import org.springframework.test.context.ActiveProfiles;

@Tag("integration")
@ActiveProfiles("test")
public abstract class BaseIntegrationTest extends PostgresTestcontainersSupport {

    protected String postgresJdbcUrl() {
        return POSTGRES.getJdbcUrl();
    }

    protected String postgresUsername() {
        return POSTGRES.getUsername();
    }

    protected String postgresPassword() {
        return POSTGRES.getPassword();
    }
    protected static void createIsolatedDatabase(String databaseName) throws Exception {
        if (databaseName == null || !databaseName.matches("[a-z][a-z0-9_]{0,62}")) {
            throw new IllegalArgumentException("invalid test database name");
        }
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}