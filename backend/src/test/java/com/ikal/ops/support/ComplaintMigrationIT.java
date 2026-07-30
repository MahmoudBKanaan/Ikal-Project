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

class ComplaintMigrationIT extends BaseIntegrationTest {
    @Test
    void migrationCreatesSkbComplaintFieldsAndDatabaseConstraints() throws Exception {
        String databaseName = "ikal_complaint_"
                + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway.configure().dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(columns(statement)).contains(
                    "id", "customer_id", "order_id", "brand_id", "category",
                    "subject", "description", "status", "assigned_to",
                    "created_at", "closed_at");
            assertThat(columns(statement, "complaint_replies")).contains(
                    "id", "complaint_id", "author_user_id", "body",
                    "customer_visible", "created_at");
            try (ResultSet metadata = statement.executeQuery("""
                    SELECT is_nullable, column_default
                    FROM information_schema.columns
                    WHERE table_schema = 'public' AND table_name = 'complaints'
                      AND column_name = 'created_at'
                    """)) {
                metadata.next();
                assertThat(metadata.getString("is_nullable")).isEqualTo("NO");
                assertThat(metadata.getString("column_default")).contains("now()");
            }

            UUID brandId = existingBrand(statement);
            statement.execute(validComplaint(brandId, "OPEN", "NULL"));
            try (ResultSet created = statement.executeQuery("""
                    SELECT created_at FROM complaints
                    WHERE brand_id = '%s' AND status = 'OPEN'
                    ORDER BY created_at DESC LIMIT 1
                    """.formatted(brandId))) {
                created.next();
                assertThat(created.getTimestamp("created_at")).isNotNull();
            }
            UUID complaintId = existingComplaint(statement, brandId);
            UUID authorId = existingAppUser(statement);
            statement.execute("""
                    INSERT INTO complaint_replies
                        (complaint_id, author_user_id, body, customer_visible)
                    VALUES ('%s', '%s', 'Reply', true)
                    """.formatted(complaintId, authorId));
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaint_replies
                                (complaint_id, author_user_id, body, customer_visible)
                            VALUES ('%s', '%s', E'Unsafe\\nreply', true)
                            """.formatted(complaintId, authorId)))
                    .hasMessageContaining("ck_complaint_replies_body_no_control_chars");
            statement.execute(validComplaint(brandId, "CLOSED", "now()"));
            UUID customerId = insertCustomer(statement);
            try (ResultSet linked = statement.executeQuery("""
                    INSERT INTO complaints
                        (customer_id, brand_id, category, subject, description)
                    VALUES ('%s', '%s', 'SERVICE', 'Customer complaint', 'Description')
                    RETURNING customer_id
                    """.formatted(customerId, brandId))) {
                linked.next();
                assertThat(linked.getObject("customer_id", UUID.class)).isEqualTo(customerId);
            }
            UUID orderId = UUID.randomUUID();
            try (ResultSet linked = statement.executeQuery("""
                    INSERT INTO complaints
                        (order_id, brand_id, category, subject, description)
                    VALUES ('%s', '%s', 'ORDER_ACCURACY', 'Order complaint', 'Description')
                    RETURNING order_id
                    """.formatted(orderId, brandId))) {
                linked.next();
                assertThat(linked.getObject("order_id", UUID.class)).isEqualTo(orderId);
            }
            for (String status : java.util.List.of(
                    "IN_REVIEW", "WAITING_CUSTOMER", "RESOLVED", "REJECTED")) {
                statement.execute(validComplaint(brandId, status, "NULL"));
            }
            assertThatThrownBy(() -> statement.execute(
                            validComplaint(brandId, "INVALID", "NULL")))
                    .hasMessageContaining("ck_complaints_status_valid");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (brand_id, category, subject, description)
                            VALUES ('%s', 'UNSUPPORTED', 'Subject', 'Description')
                            """.formatted(brandId)))
                    .hasMessageContaining("ck_complaints_category_valid");
            assertThatThrownBy(() -> statement.execute(
                            validComplaint(brandId, "CLOSED", "NULL")))
                    .hasMessageContaining("ck_complaints_closed_at");
            assertThatThrownBy(() -> statement.execute(
                            validComplaint(brandId, "IN_REVIEW", "now()")))
                    .hasMessageContaining("ck_complaints_closed_at");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (brand_id, category, subject, description, status,
                                 created_at, closed_at)
                            VALUES ('%s', 'OTHER', 'Subject', 'Description', 'CLOSED',
                                    now(), now() - interval '1 second')
                            """.formatted(brandId)))
                    .hasMessageContaining("ck_complaints_closed_after_created");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (brand_id, category, subject, description)
                            VALUES ('%s', 'OTHER', E'Unsafe\\nsubject', 'Description')
                            """.formatted(brandId)))
                    .hasMessageContaining("ck_complaints_subject_no_control_chars");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (brand_id, category, subject, description)
                            VALUES ('%s', 'OTHER', 'Subject', E'Unsafe\\ndescription')
                            """.formatted(brandId)))
                    .hasMessageContaining("ck_complaints_description_no_control_chars");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (brand_id, category, subject, description)
                            VALUES ('%s', 'OTHER', 'Subject', '%s')
                            """.formatted(brandId, "D".repeat(4001))))
                    .hasMessageContaining("ck_complaints_description_length");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (brand_id, category, subject, description, assigned_to)
                            VALUES ('%s', 'OTHER', 'Subject', 'Description', '%s')
                            """.formatted(brandId, UUID.randomUUID())))
                    .hasMessageContaining("complaints_assigned_to_fkey");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (customer_id, brand_id, category, subject, description)
                            VALUES ('%s', '%s', 'OTHER', 'Subject', 'Description')
                            """.formatted(UUID.randomUUID(), brandId)))
                    .hasMessageContaining("complaints_customer_id_fkey");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (brand_id, category, subject, description)
                            VALUES ('%s', 'OTHER', 'Subject', 'Description')
                            """.formatted(UUID.randomUUID())))
                    .hasMessageContaining("complaints_brand_id_fkey");
            assertThatThrownBy(() -> statement.execute("""
                            INSERT INTO complaints
                                (category, subject, description)
                            VALUES ('OTHER', 'Subject', 'Description')
                            """))
                    .hasMessageContaining("brand_id");
        }
    }

    private static java.util.Set<String> columns(Statement statement) throws Exception {
        return columns(statement, "complaints");
    }

    private static java.util.Set<String> columns(Statement statement, String table)
            throws Exception {
        java.util.Set<String> columns = new java.util.HashSet<>();
        try (ResultSet result = statement.executeQuery("""
                SELECT column_name FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = '%s'
                """.formatted(table))) {
            while (result.next()) columns.add(result.getString(1));
        }
        return columns;
    }

    private static UUID existingComplaint(Statement statement, UUID brandId) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                SELECT id FROM complaints WHERE brand_id = '%s' ORDER BY created_at LIMIT 1
                """.formatted(brandId))) {
            result.next();
            return result.getObject(1, UUID.class);
        }
    }

    private static UUID existingAppUser(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO app_users
                    (ikal_company_id, email, display_name, user_type, status, mfa_enabled)
                VALUES ('00000000-0000-0000-0000-000000000001',
                        'complaint-reply@example.com', 'Complaint Agent',
                        'INTERNAL', 'ACTIVE', false)
                RETURNING id
                """)) {
            result.next();
            return result.getObject(1, UUID.class);
        }
    }

    private static UUID existingBrand(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("SELECT id FROM brands LIMIT 1")) {
            result.next();
            return result.getObject(1, UUID.class);
        }
    }

    private static UUID insertCustomer(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO customers (ikal_company_id, full_name, phone)
                VALUES ('00000000-0000-0000-0000-000000000001',
                        'Complaint Customer', '+966500000099')
                RETURNING id
                """)) {
            result.next();
            return result.getObject(1, UUID.class);
        }
    }

    private static String validComplaint(UUID brandId, String status, String closedAt) {
        return """
                INSERT INTO complaints
                    (brand_id, category, subject, description, status, closed_at)
                VALUES ('%s', 'OTHER', 'Subject', 'Description', '%s', %s)
                """.formatted(brandId, status, closedAt);
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}
