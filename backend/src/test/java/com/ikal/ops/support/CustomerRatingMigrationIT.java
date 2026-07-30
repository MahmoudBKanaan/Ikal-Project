package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class CustomerRatingMigrationIT extends BaseIntegrationTest {
    @Test
    void migrationEnforcesRatingBoundsModerationAndDuplicateOrderRatings() throws Exception {
        String databaseName = "ikal_customer_rating_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID customerId = insertCustomer(statement, "+966500000007");
            UUID orderId = UUID.randomUUID();
            insertRating(statement, customerId, orderId, 5, "Excellent");

            assertThatThrownBy(() -> insertRating(statement, customerId, orderId, 4, "Duplicate"))
                    .hasMessageContaining("uq_customer_ratings_customer_order_item");
            UUID anotherCustomerId = insertCustomer(statement, "+966500000008");
            insertRating(statement, anotherCustomerId, orderId, 5, "Independent customer");
            statement.execute("""
                    UPDATE customer_ratings
                    SET deleted_at = now(), deleted_by = '%s'
                    WHERE customer_id = '%s' AND order_id = '%s'
                    """.formatted(UUID.randomUUID(), customerId, orderId));
            insertRating(statement, customerId, orderId, 4, "Replacement after deletion");
            assertThatThrownBy(() -> insertRating(
                            statement, customerId, UUID.randomUUID(), 6, "Invalid score"))
                    .hasMessageContaining("ck_customer_ratings_value");
            assertThatThrownBy(() -> insertRating(
                            statement, customerId, UUID.randomUUID(), 4, "C".repeat(4001)))
                    .hasMessageContaining("ck_customer_ratings_comment_length");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO customer_ratings (customer_id, order_id, rating, status)
                            VALUES ('%s', '%s', 4, 'UNMODERATED')
                            """.formatted(customerId, UUID.randomUUID())))
                    .hasMessageContaining("ck_customer_ratings_status_valid");
        }
    }

    private static void insertRating(
            Statement statement, UUID customerId, UUID orderId, int rating, String comment)
            throws Exception {
        statement.execute("""
                INSERT INTO customer_ratings (customer_id, order_id, rating, comment)
                VALUES ('%s', '%s', %d, '%s')
                """.formatted(customerId, orderId, rating, comment.replace("'", "''")));
    }

    private static UUID insertCustomer(Statement statement, String phone) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Rating Customer', '%s')
                RETURNING id
                """.formatted(phone))) {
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
