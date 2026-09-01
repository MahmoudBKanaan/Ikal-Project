package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class BlacklistRecordMigrationIT extends BaseIntegrationTest {
    @Test
    void migrationEnforcesCustomerActorReasonStatusAndSingleActiveRecord() throws Exception {
        String databaseName = "ikal_blacklist_" + UUID.randomUUID().toString().replace("-", "");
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
            statement.execute(validRecord(customerId, actorId, "سلوك احتيالي متكرر"));

            assertThatThrownBy(() -> statement.execute(validRecord(
                            customerId, actorId, "Second active record")))
                    .hasMessageContaining("uq_customer_blacklist_one_active");
            assertThatThrownBy(() -> statement.execute(validRecord(
                            customerId, actorId, "R".repeat(2001))))
                    .hasMessageContaining("value too long");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO customer_blacklist_records
                                (customer_id, case_name, reason, status, created_by,
                                 scope_type, scope_id, reason_code, evidence)
                            VALUES ('%s', 'Invalid status case', 'Reason', 'UNKNOWN', '%s',
                                    'IKAL_COMPANY',
                                    '00000000-0000-0000-0000-000000000001',
                                    'OTHER', 'Evidence')
                            """.formatted(customerId, actorId)))
                    .hasMessageContaining("ck_customer_blacklist_status_valid");
            assertThatThrownBy(() -> statement.execute(validRecord(
                            UUID.randomUUID(), actorId, "Unknown customer")))
                    .hasMessageContaining("foreign key");
        }
    }

    private static String validRecord(UUID customerId, UUID actorId, String reason) {
        return """
                INSERT INTO customer_blacklist_records (
                    customer_id, case_name, reason, created_by, status,
                    scope_type, scope_id, reason_code, evidence)
                VALUES ('%s', 'Migration blacklist case', '%s', '%s', 'ACTIVE',
                    'IKAL_COMPANY', '00000000-0000-0000-0000-000000000001',
                    'OTHER', 'Migration evidence')
                """.formatted(customerId, reason.replace("'", "''"), actorId);
    }

    private static UUID insertActor(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO app_users
                    (email, display_name, status, ikal_company_id, user_type)
                VALUES
                    ('blacklist.admin@ikal.test', 'Blacklist Admin', 'ACTIVE',
                     '00000000-0000-0000-0000-000000000001', 'INTERNAL')
                RETURNING id
                """)) {
            result.next();
            return result.getObject(1, UUID.class);
        }
    }

    private static UUID insertCustomer(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001',
                        'Blacklist Customer', '+966500000007')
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
