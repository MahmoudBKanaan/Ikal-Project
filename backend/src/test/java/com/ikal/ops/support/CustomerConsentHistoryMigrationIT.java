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

class CustomerConsentHistoryMigrationIT extends BaseIntegrationTest {
    @Test
    void historyIsOrderedEvidenceProtectedFromUpdateDeleteAndTruncate() throws Exception {
        String databaseName = "ikal_consent_history_"
                + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID actorId = insertActor(statement);
            UUID customerId = insertCustomer(statement);
            UUID consentId = insertConsent(statement, customerId);
            UUID historyId = insertHistory(statement, customerId, consentId, actorId);

            try (ResultSet result = statement.executeQuery("""
                    SELECT action, source FROM customer_consent_history WHERE id = '%s'
                    """.formatted(historyId))) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString("action")).isEqualTo("GRANTED");
                assertThat(result.getString("source")).isEqualTo("MOBILE_APP");
            }
            assertThatThrownBy(() -> statement.execute("""
                            UPDATE customer_consent_history SET source = 'WEB' WHERE id = '%s'
                            """.formatted(historyId)))
                    .hasMessageContaining("append-only");
            assertThatThrownBy(() -> statement.execute("""
                            DELETE FROM customer_consent_history WHERE id = '%s'
                            """.formatted(historyId)))
                    .hasMessageContaining("append-only");
            assertThatThrownBy(() -> statement.execute("TRUNCATE customer_consent_history"))
                    .hasMessageContaining("append-only");
        }
    }

    private static UUID insertActor(Statement statement) throws Exception {
        return returnedId(statement, """
                INSERT INTO app_users (email, display_name, status, ikal_company_id, user_type)
                VALUES ('consent.history@ikal.test', 'Consent History', 'ACTIVE',
                        '00000000-0000-0000-0000-000000000001', 'CUSTOMER') RETURNING id
                """);
    }

    private static UUID insertCustomer(Statement statement) throws Exception {
        return returnedId(statement, """
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001',
                        'Consent History Customer', '+966500000034') RETURNING id
                """);
    }

    private static UUID insertConsent(Statement statement, UUID customerId) throws Exception {
        return returnedId(statement, """
                INSERT INTO customer_consents (customer_id, type, granted, granted_at, source)
                VALUES ('%s', 'MARKETING', true, now(), 'MOBILE_APP') RETURNING id
                """.formatted(customerId));
    }

    private static UUID insertHistory(
            Statement statement, UUID customerId, UUID consentId, UUID actorId) throws Exception {
        return returnedId(statement, """
                INSERT INTO customer_consent_history
                    (customer_id, consent_id, type, action, source, occurred_at, actor_user_id)
                VALUES ('%s', '%s', 'MARKETING', 'GRANTED', 'MOBILE_APP', now(), '%s')
                RETURNING id
                """.formatted(customerId, consentId, actorId));
    }

    private static UUID returnedId(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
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
