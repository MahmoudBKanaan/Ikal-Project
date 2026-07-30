package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class BrandNullableLegalEntityMigrationIT extends BaseIntegrationTest {

    @Test
    void migratedSchemaAllowsBrandWithoutLegalEntity() throws Exception {
        String databaseName = "ikal_nullable_brand_le_" + UUID.randomUUID().toString().replace("-", "");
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
            assertBrandLegalEntityColumnIsNullable(statement);

            UUID companyId = insertCompany(statement);
            UUID brandId = insertBrandWithoutLegalEntity(statement, companyId);

            try (ResultSet result = statement.executeQuery(
                    "SELECT legal_entity_id FROM brands WHERE id = '" + brandId + "'")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getObject("legal_entity_id", UUID.class)).isNull();
                assertThat(result.next()).isFalse();
            }

            try (ResultSet constraint = statement.executeQuery(
                    """
                    SELECT pg_get_constraintdef(oid) AS definition
                    FROM pg_constraint
                    WHERE conname = 'fk_brands_legal_entity'
                    """)) {
                assertThat(constraint.next()).isTrue();
                assertThat(constraint.getString("definition"))
                        .contains("FOREIGN KEY (legal_entity_id)")
                        .doesNotContain("NOT NULL");
                assertThat(constraint.next()).isFalse();
            }
        }
    }

    private static void assertBrandLegalEntityColumnIsNullable(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                SELECT is_nullable
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'brands'
                  AND column_name = 'legal_entity_id'
                """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString("is_nullable")).isEqualTo("YES");
            assertThat(result.next()).isFalse();
        }
    }

    private static UUID insertCompany(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                INSERT INTO ikal_companies
                    (name_en, name_ar, code, country_code, timezone, default_currency, status)
                VALUES ('Nullable Brand Company', 'شركة اختبار', 'NULLABLE-BRAND-%s',
                        'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """.formatted(UUID.randomUUID().toString().substring(0, 8)))) {
            assertThat(result.next()).isTrue();
            return result.getObject(1, UUID.class);
        }
    }

    private static UUID insertBrandWithoutLegalEntity(Statement statement, UUID companyId) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                INSERT INTO brands
                    (ikal_company_id, legal_entity_id, name_en, name_ar,
                     brand_code, brand_type, positioning, status)
                VALUES ('%s', NULL, 'Independent Brand', 'علامة مستقلة',
                        'INDEPENDENT-%s', 'RESTAURANT', 'CORE', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, UUID.randomUUID().toString().substring(0, 8)))) {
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
