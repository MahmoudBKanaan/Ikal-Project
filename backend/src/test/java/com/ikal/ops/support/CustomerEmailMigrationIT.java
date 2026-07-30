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

class CustomerEmailMigrationIT extends BaseIntegrationTest {
    @Test
    void storesOptionalCustomerEmailAndEnforcesNonblankLengthWhenPresent() throws Exception {
        String databaseName = "ikal_customer_email_"
                + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID withoutEmail = insertCustomer(statement, null, "+966500000027");
            String email = "customer@example.com";
            UUID withEmail = insertCustomer(statement, email, "+966500000028");

            try (ResultSet result = statement.executeQuery("""
                    SELECT id, email FROM customers
                    WHERE id IN ('%s', '%s') ORDER BY email NULLS FIRST
                    """.formatted(withoutEmail, withEmail))) {
                assertThat(result.next()).isTrue();
                assertThat(result.getObject("id", UUID.class)).isEqualTo(withoutEmail);
                assertThat(result.getString("email")).isNull();
                assertThat(result.next()).isTrue();
                assertThat(result.getObject("id", UUID.class)).isEqualTo(withEmail);
                assertThat(result.getString("email")).isEqualTo(email);
            }

            assertThatThrownBy(() -> insertCustomer(statement, "   ", "+966500000029"))
                    .hasMessageContaining("ck_customers_email_not_blank");
            assertThatThrownBy(() -> insertCustomer(
                            statement, "e".repeat(256), "+966500000030"))
                    .hasMessageContaining("value too long");
        }
    }

    private static UUID insertCustomer(
            Statement statement, String email, String phone) throws Exception {
        String emailValue = email == null ? "NULL" : "'" + email.replace("'", "''") + "'";
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone, email)
                VALUES ('00000000-0000-0000-0000-000000000001',
                        'Email Customer', '%s', %s)
                RETURNING id
                """.formatted(phone, emailValue))) {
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
