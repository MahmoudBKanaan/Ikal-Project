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

class CustomerPhoneMigrationIT extends BaseIntegrationTest {
    @Test
    void storesCustomerPhoneAndEnforcesRequiredLength() throws Exception {
        String databaseName = "ikal_customer_phone_"
                + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            String phone = "+966 50 123 4567";
            UUID customerId = insertCustomer(statement, phone);

            try (ResultSet result = statement.executeQuery("""
                    SELECT phone, normalized_phone_search_text FROM customers WHERE id = '%s'
                    """.formatted(customerId))) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString("phone")).isEqualTo(phone);
                assertThat(result.getString("normalized_phone_search_text"))
                        .isEqualTo("966501234567");
            }

            UUID arabicDigits = insertCustomer(statement, "٠٥٥-١٢٣-٤٥٦٧");
            try (ResultSet result = statement.executeQuery("""
                    SELECT phone FROM customers
                    WHERE normalized_phone_search_text = '966551234567'
                    """)) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString("phone")).isEqualTo("٠٥٥-١٢٣-٤٥٦٧");
            }

            statement.execute("""
                    UPDATE customers SET phone = '00966 56 123 4567' WHERE id = '%s'
                    """.formatted(arabicDigits));
            try (ResultSet result = statement.executeQuery("""
                    SELECT normalized_phone_search_text FROM customers WHERE id = '%s'
                    """.formatted(arabicDigits))) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString(1)).isEqualTo("966561234567");
            }

            assertThatThrownBy(() -> insertCustomer(statement, "   "))
                    .hasMessageContaining("ck_customers_phone_not_blank");
            assertThatThrownBy(() -> insertCustomer(statement, "1".repeat(51)))
                    .hasMessageContaining("value too long");
        }
    }

    private static UUID insertCustomer(Statement statement, String phone) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Phone Customer', '%s')
                RETURNING id
                """.formatted(phone.replace("'", "''")))) {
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
