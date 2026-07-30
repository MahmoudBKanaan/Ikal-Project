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

class CustomerAddressMigrationIT extends BaseIntegrationTest {
    @Test
    void migrationEnforcesOwnershipCoordinatesAndOneActiveDefault() throws Exception {
        String databaseName = "ikal_customer_address_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID customerId = insertCustomer(statement);
            insertAddress(statement, customerId, true, "24.713552", "46.675296");
            insertAddress(statement, customerId, false, null, null);

            try (ResultSet count = statement.executeQuery(
                    "SELECT count(*) FROM customer_addresses WHERE customer_id = '" + customerId + "'")) {
                assertThat(count.next()).isTrue();
                assertThat(count.getInt(1)).isEqualTo(2);
            }
            assertThatThrownBy(() -> insertAddress(
                            statement, customerId, true, "24.700000", "46.600000"))
                    .hasMessageContaining("uq_customer_addresses_one_default_per_customer");
            assertThatThrownBy(() -> insertAddress(
                            statement, customerId, false, "90.000001", "46.600000"))
                    .hasMessageContaining("ck_customer_addresses_latitude_range");
            assertThatThrownBy(() -> insertAddress(
                            statement, UUID.randomUUID(), false, null, null))
                    .hasMessageContaining("customer_addresses_customer_id_fkey");
        }
    }

    private static UUID insertCustomer(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Address Customer', '+966500000009')
                RETURNING id
                """)) {
            assertThat(result.next()).isTrue();
            return result.getObject(1, UUID.class);
        }
    }

    private static void insertAddress(
            Statement statement, UUID customerId, boolean isDefault, String latitude, String longitude)
            throws Exception {
        String lat = latitude == null ? "NULL" : "'" + latitude + "'";
        String lon = longitude == null ? "NULL" : "'" + longitude + "'";
        statement.execute("""
                INSERT INTO customer_addresses (
                    customer_id, label, city, district, address_line,
                    latitude, longitude, default_address
                ) VALUES ('%s', 'Home', 'Riyadh', 'Olaya', 'King Fahd Road', %s, %s, %s)
                """.formatted(customerId, lat, lon, isDefault));
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}
