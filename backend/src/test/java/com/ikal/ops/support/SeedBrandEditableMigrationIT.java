package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class SeedBrandEditableMigrationIT extends BaseIntegrationTest {

    private static final UUID LUQMA_ID = UUID.fromString("00000000-0000-0000-0000-000000000104");

    @Test
    void seededBrandIsAnEditableDatabaseRecord() throws Exception {
        String databaseName = "ikal_editable_seed_brand_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway flyway = Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
        flyway.validate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID originalCompanyId;
            try (ResultSet original = statement.executeQuery(
                    "SELECT ikal_company_id FROM brands WHERE id = '" + LUQMA_ID + "'")) {
                assertThat(original.next()).isTrue();
                originalCompanyId = original.getObject("ikal_company_id", UUID.class);
                assertThat(original.next()).isFalse();
            }

            int updated = statement.executeUpdate(
                    """
                    UPDATE brands
                    SET name_en = 'Luqma Updated',
                        name_ar = 'لقمة المحدثة',
                        positioning = 'CORE',
                        description_en = 'Updated by an authorized management operation',
                        description_ar = 'وصف محدث',
                        normalized_search_text = ikal_normalize_arabic_search('لقمة المحدثة Luqma Updated'),
                        status = 'INACTIVE',
                        updated_at = now(),
                        version = version + 1
                    WHERE id = '00000000-0000-0000-0000-000000000104'
                    """);
            assertThat(updated).isEqualTo(1);

            try (ResultSet edited = statement.executeQuery(
                    """
                    SELECT id, ikal_company_id, legal_entity_id, brand_code, name_en, name_ar,
                           positioning, description_en, description_ar, status, version
                    FROM brands
                    WHERE id = '00000000-0000-0000-0000-000000000104'
                    """)) {
                assertThat(edited.next()).isTrue();
                assertThat(edited.getObject("id", UUID.class)).isEqualTo(LUQMA_ID);
                assertThat(edited.getObject("ikal_company_id", UUID.class)).isEqualTo(originalCompanyId);
                assertThat(edited.getObject("legal_entity_id", UUID.class)).isNull();
                assertThat(edited.getString("brand_code")).isEqualTo("LUQMA");
                assertThat(edited.getString("name_en")).isEqualTo("Luqma Updated");
                assertThat(edited.getString("name_ar")).isEqualTo("لقمة المحدثة");
                assertThat(edited.getString("positioning")).isEqualTo("CORE");
                assertThat(edited.getString("description_en"))
                        .isEqualTo("Updated by an authorized management operation");
                assertThat(edited.getString("description_ar")).isEqualTo("وصف محدث");
                assertThat(edited.getString("status")).isEqualTo("INACTIVE");
                assertThat(edited.getLong("version")).isEqualTo(1L);
                assertThat(edited.next()).isFalse();
            }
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
