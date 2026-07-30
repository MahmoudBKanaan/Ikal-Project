package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class CustomerConsentMigrationIT extends BaseIntegrationTest {
    @Test
    void migrationEnforcesPurposeUniquenessAndConsentTimestamps() throws Exception {
        String databaseName = "ikal_customer_consent_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID customerId = insertCustomer(statement);
            statement.execute(grantSql(customerId, "CUSTOMER_PRIVACY_NOTICE"));

            assertThatThrownBy(() -> statement.execute(
                            grantSql(customerId, "CUSTOMER_PRIVACY_NOTICE")))
                    .hasMessageContaining("uk_customer_consents_customer_type");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO customer_consents (
                                customer_id, type, granted, granted_at, withdrawn_at, source
                            ) VALUES ('%s', 'MARKETING', false, now(), NULL, 'MOBILE_APP')
                            """.formatted(customerId)))
                    .hasMessageContaining("ck_customer_consents_state_timestamps");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO customer_consents (
                                customer_id, type, granted, granted_at, source
                            ) VALUES ('%s', 'UNSUPPORTED', true, now(), 'MOBILE_APP')
                            """.formatted(customerId)))
                    .hasMessageContaining("ck_customer_consents_type_valid");
        }
    }

    private static String grantSql(UUID customerId, String type) {
        return """
                INSERT INTO customer_consents (
                    customer_id, type, granted, granted_at, source
                ) VALUES ('%s', '%s', true, now(), 'MOBILE_APP')
                """.formatted(customerId, type);
    }

    private static UUID insertCustomer(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Consent Customer', '+966500000008')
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
