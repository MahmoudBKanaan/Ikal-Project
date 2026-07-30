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

class LegalDocumentVersionMigrationIT extends BaseIntegrationTest {

    @Test
    void databaseEnforcesPerTypeVersionsAndImmutableDocumentIdentity() throws Exception {
        String databaseName = "ikal_legal_versions_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection = DriverManager.getConnection(
                        jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID versionOne = insert(statement, "PRIVACY_POLICY", "1.0");
            UUID versionTwo = insert(statement, "PRIVACY_POLICY", "2.0");
            UUID otherTypeSameVersion = insert(statement, "COOKIE_POLICY", "1.0");

            assertThat(versionOne).isNotEqualTo(versionTwo);
            assertThat(otherTypeSameVersion).isNotEqualTo(versionOne);
            try (ResultSet versions = statement.executeQuery(
                    "SELECT document_version FROM legal_documents "
                            + "WHERE type = 'PRIVACY_POLICY' ORDER BY document_version")) {
                assertThat(versions.next()).isTrue();
                assertThat(versions.getString(1)).isEqualTo("1.0");
                assertThat(versions.next()).isTrue();
                assertThat(versions.getString(1)).isEqualTo("2.0");
                assertThat(versions.next()).isFalse();
            }

            assertThatThrownBy(() -> insert(statement, "PRIVACY_POLICY", "1.0"))
                    .hasMessageContaining("uk_legal_documents_type_document_version");
            assertThatThrownBy(() -> statement.execute(
                            "UPDATE legal_documents SET document_version = '3.0' WHERE id = '"
                                    + versionOne + "'"))
                    .hasMessageContaining("legal document type and document version are immutable");
            assertThatThrownBy(() -> statement.execute(
                            "UPDATE legal_documents SET type = 'TERMS_AND_CONDITIONS' WHERE id = '"
                                    + versionOne + "'"))
                    .hasMessageContaining("legal document type and document version are immutable");
        }
    }

    private static UUID insert(Statement statement, String type, String version) throws Exception {
        try (ResultSet result = statement.executeQuery("""
                INSERT INTO legal_documents (
                    type, document_version, title_en, title_ar, body_en, body_ar
                ) VALUES ('%s', '%s', 'Title', 'العنوان', '<p>Body</p>', '<p>النص</p>')
                RETURNING id
                """.formatted(type, version))) {
            assertThat(result.next()).isTrue();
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
