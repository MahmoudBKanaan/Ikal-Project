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

class CustomerStatusMigrationIT extends BaseIntegrationTest {
    @Test
    void defaultsToPendingAndAcceptsOnlySkbCustomerStatuses() throws Exception {
        String databaseName = "ikal_customer_status_"
                + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID customerId = insertCustomer(statement, null, "+966500000032");
            try (ResultSet result = statement.executeQuery("""
                    SELECT status FROM customers WHERE id = '%s'
                    """.formatted(customerId))) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString("status")).isEqualTo("PENDING_VERIFICATION");
            }

            for (String status : new String[] {"ACTIVE", "INACTIVE", "BLOCKED"}) {
                insertCustomer(statement, status, "+9665000000" + status.length());
            }
            assertThatThrownBy(() -> insertCustomer(
                            statement, "UNRECOGNIZED", "+966500000033"))
                    .hasMessageContaining("ck_customers_status_valid");
        }
    }

    private static UUID insertCustomer(
            Statement statement, String status, String phone) throws Exception {
        String statusColumn = status == null ? "" : ", status";
        String statusValue = status == null ? "" : ", '" + status + "'";
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone%s)
                VALUES ('00000000-0000-0000-0000-000000000001',
                        'Status Customer', '%s'%s)
                RETURNING id
                """.formatted(statusColumn, phone, statusValue))) {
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
