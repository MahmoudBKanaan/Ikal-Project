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

class CustomerFullNameMigrationIT extends BaseIntegrationTest {
    @Test
    void storesCompleteUtf8CustomerNameAndEnforcesRequiredLength() throws Exception {
        String databaseName = "ikal_customer_full_name_"
                + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            String fullName = "عبد الرحمن بن محمد Al-Qahtani";
            UUID customerId = insertCustomer(statement, fullName, "+966500000021");

            try (ResultSet result = statement.executeQuery("""
                    SELECT full_name FROM customers WHERE id = '%s'
                    """.formatted(customerId))) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString("full_name")).isEqualTo(fullName);
            }

            assertThatThrownBy(() -> insertCustomer(statement, "   ", "+966500000022"))
                    .hasMessageContaining("ck_customers_full_name_not_blank");
            assertThatThrownBy(() -> insertCustomer(
                            statement, "N".repeat(256), "+966500000023"))
                    .hasMessageContaining("value too long");
            assertThatThrownBy(() -> insertCustomer(
                            statement, "Customer\nName", "+966500000024"))
                    .hasMessageContaining("ck_customers_full_name_no_control_chars");
        }
    }

    private static UUID insertCustomer(
            Statement statement, String fullName, String phone) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', '%s', '%s')
                RETURNING id
                """.formatted(fullName.replace("'", "''"), phone))) {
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
