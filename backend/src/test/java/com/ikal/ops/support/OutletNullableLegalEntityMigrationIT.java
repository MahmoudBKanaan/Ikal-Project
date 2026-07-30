package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class OutletNullableLegalEntityMigrationIT extends BaseIntegrationTest {

    @Test
    void migratedSchemaAllowsOutletWithoutLegalEntity() throws Exception {
        String databaseName = "ikal_nullable_outlet_le_" + UUID.randomUUID().toString().replace("-", "");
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
            assertOutletLegalEntityColumnIsNullable(statement);

            UUID companyId = insertCompany(statement);
            UUID brandId = insertBrand(statement, companyId);
            UUID outletId = insertOutletWithoutLegalEntity(statement, companyId, brandId);

            try (ResultSet result = statement.executeQuery(
                    "SELECT brand_id, legal_entity_id FROM outlets WHERE id = '" + outletId + "'")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getObject("brand_id", UUID.class)).isEqualTo(brandId);
                assertThat(result.getObject("legal_entity_id", UUID.class)).isNull();
                assertThat(result.next()).isFalse();
            }

            try (ResultSet constraint = statement.executeQuery(
                    """
                    SELECT pg_get_constraintdef(oid) AS definition
                    FROM pg_constraint
                    WHERE conname = 'outlets_legal_entity_id_fkey'
                       OR conname = 'fk_outlets_legal_entity'
                    """)) {
                assertThat(constraint.next()).isTrue();
                assertThat(constraint.getString("definition"))
                        .contains("FOREIGN KEY (legal_entity_id)")
                        .doesNotContain("NOT NULL");
                assertThat(constraint.next()).isFalse();
            }
        }
    }

    private static void assertOutletLegalEntityColumnIsNullable(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                SELECT is_nullable
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'outlets'
                  AND column_name = 'legal_entity_id'
                """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString("is_nullable")).isEqualTo("YES");
            assertThat(result.next()).isFalse();
        }
    }

    private static UUID insertCompany(Statement statement) throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO ikal_companies
                    (name_en, name_ar, code, country_code, timezone, default_currency, status)
                VALUES ('Nullable Outlet Company', 'شركة اختبار', 'NULLABLE-OUTLET-%s',
                        'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """.formatted(UUID.randomUUID().toString().substring(0, 8)));
    }

    private static UUID insertBrand(Statement statement, UUID companyId) throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO brands
                    (ikal_company_id, legal_entity_id, name_en, name_ar,
                     brand_code, brand_type, positioning, status)
                VALUES ('%s', NULL, 'Outlet Test Brand', 'علامة اختبار',
                        'OUTLET-TEST-%s', 'RESTAURANT', 'CORE', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, UUID.randomUUID().toString().substring(0, 8)));
    }

    private static UUID insertOutletWithoutLegalEntity(Statement statement, UUID companyId, UUID brandId)
            throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO outlets
                    (ikal_company_id, legal_entity_id, brand_id, name_en, name_ar,
                     outlet_type, city, status)
                VALUES ('%s', NULL, '%s', 'Outlet Without Legal Entity', 'فرع دون كيان قانوني',
                        'PHYSICAL_BRANCH', 'Abha', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, brandId));
    }

    private static UUID insertReturningId(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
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
