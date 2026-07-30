package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class CustomerCommentMigrationIT extends BaseIntegrationTest {
    @Test
    void migrationEnforcesTargetBodyAndModerationConstraints() throws Exception {
        String databaseName = "ikal_customer_comment_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID customerId = insertCustomer(statement);
            statement.execute(validComment(customerId, UUID.randomUUID(), "تعليق صالح"));

            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO customer_comments (customer_id, body)
                            VALUES ('%s', 'Missing target')
                            """.formatted(customerId)))
                    .hasMessageContaining("ck_customer_comments_target");
            assertThatThrownBy(() -> statement.execute(
                            validComment(customerId, UUID.randomUUID(), "C".repeat(4001))))
                    .hasMessageContaining("ck_customer_comments_body_length");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO customer_comments (customer_id, order_id, body, status)
                            VALUES ('%s', '%s', 'Body', 'UNMODERATED')
                            """.formatted(customerId, UUID.randomUUID())))
                    .hasMessageContaining("ck_customer_comments_status_valid");
        }
    }

    private static String validComment(UUID customerId, UUID orderId, String body) {
        return """
                INSERT INTO customer_comments (customer_id, order_id, body)
                VALUES ('%s', '%s', '%s')
                """.formatted(customerId, orderId, body.replace("'", "''"));
    }

    private static UUID insertCustomer(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Comment Customer', '+966500000006')
                RETURNING id
                """)) {
            result.next();
            return result.getObject(1, UUID.class);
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
