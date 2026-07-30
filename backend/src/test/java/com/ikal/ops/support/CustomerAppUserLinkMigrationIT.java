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

class CustomerAppUserLinkMigrationIT extends BaseIntegrationTest {
    @Test
    void customersMayBeGuestsOrUniquelyLinkedToAnExistingAppUser() throws Exception {
        String databaseName = "ikal_customer_user_link_"
                + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID firstGuest = insertCustomer(statement, null, "+966500000011");
            UUID secondGuest = insertCustomer(statement, null, "+966500000012");
            assertThat(firstGuest).isNotEqualTo(secondGuest);

            UUID appUserId = insertAppUser(statement);
            UUID linkedCustomer = insertCustomer(statement, appUserId, "+966500000013");
            try (ResultSet result = statement.executeQuery("""
                    SELECT app_user_id FROM customers WHERE id = '%s'
                    """.formatted(linkedCustomer))) {
                assertThat(result.next()).isTrue();
                assertThat(result.getObject(1, UUID.class)).isEqualTo(appUserId);
            }

            assertThatThrownBy(() -> insertCustomer(
                            statement, appUserId, "+966500000014"))
                    .hasMessageContaining("uq_customers_app_user_id");
            assertThatThrownBy(() -> insertCustomer(
                            statement, UUID.randomUUID(), "+966500000015"))
                    .hasMessageContaining("customers_app_user_id_fkey");
        }
    }

    private static UUID insertAppUser(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO app_users
                    (email, display_name, status, ikal_company_id, user_type)
                VALUES
                    ('customer.link@ikal.test', 'Customer Link', 'ACTIVE',
                     '00000000-0000-0000-0000-000000000001', 'CUSTOMER')
                RETURNING id
                """)) {
            result.next();
            return result.getObject(1, UUID.class);
        }
    }

    private static UUID insertCustomer(
            Statement statement, UUID appUserId, String phone) throws Exception {
        String linkedUser = appUserId == null ? "NULL" : "'" + appUserId + "'";
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, app_user_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', %s,
                        'Customer', '%s')
                RETURNING id
                """.formatted(linkedUser, phone))) {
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
