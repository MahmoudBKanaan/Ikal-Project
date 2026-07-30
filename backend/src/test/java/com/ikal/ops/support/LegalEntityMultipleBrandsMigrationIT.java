package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class LegalEntityMultipleBrandsMigrationIT extends BaseIntegrationTest {

    @Test
    void migratedSchemaAllowsOneLegalEntityToOwnMultipleBrands() throws Exception {
        String databaseName = "ikal_multi_brand_le_" + UUID.randomUUID().toString().replace("-", "");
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
            UUID companyId = insertCompany(statement);
            UUID legalEntityId = insertLegalEntityWithoutLegacyBrand(statement, companyId);
            UUID firstBrandId = insertBrand(statement, companyId, legalEntityId, "MULTI-BRAND-A");
            UUID secondBrandId = insertBrand(statement, companyId, legalEntityId, "MULTI-BRAND-B");

            try (ResultSet brands = statement.executeQuery(
                    """
                    SELECT id
                    FROM brands
                    WHERE legal_entity_id = '%s'
                    ORDER BY id
                    """.formatted(legalEntityId))) {
                Set<UUID> ownedBrandIds = new HashSet<>();
                while (brands.next()) {
                    ownedBrandIds.add(brands.getObject("id", UUID.class));
                }
                assertThat(ownedBrandIds).containsExactlyInAnyOrder(firstBrandId, secondBrandId);
            }

            try (ResultSet indexes = statement.executeQuery(
                    """
                    SELECT indexname
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                      AND tablename = 'brands'
                      AND indexdef ILIKE 'CREATE UNIQUE INDEX%legal_entity_id%'
                    """)) {
                assertThat(indexes.next())
                        .as("brands.legal_entity_id must be indexed but not unique")
                        .isFalse();
            }

            try (ResultSet index = statement.executeQuery(
                    """
                    SELECT indexdef
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                      AND indexname = 'ix_brands_legal_entity_id'
                    """)) {
                assertThat(index.next()).isTrue();
                assertThat(index.getString("indexdef")).contains("legal_entity_id").doesNotContain("UNIQUE");
                assertThat(index.next()).isFalse();
            }
        }
    }

    private static UUID insertCompany(Statement statement) throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO ikal_companies
                    (name_en, name_ar, code, country_code, timezone, default_currency, status)
                VALUES ('Multi Brand Company', 'شركة متعددة العلامات', 'MULTI-%s',
                        'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """.formatted(UUID.randomUUID()));
    }

    private static UUID insertLegalEntityWithoutLegacyBrand(Statement statement, UUID companyId) throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO legal_entities
                    (ikal_company_id, brand_id, legal_name_en, legal_name_ar,
                     commercial_registration_number, country_code, status)
                VALUES ('%s', NULL, 'Multi Brand Legal Entity', 'كيان متعدد العلامات',
                        'CR-MULTI-%s', 'SA', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, UUID.randomUUID()));
    }

    private static UUID insertBrand(
            Statement statement, UUID companyId, UUID legalEntityId, String code) throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO brands
                    (ikal_company_id, legal_entity_id, name_en, name_ar,
                     brand_code, brand_type, positioning, status)
                VALUES ('%s', '%s', '%s', 'علامة اختبار', '%s-%s',
                        'RESTAURANT', 'CORE', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, legalEntityId, code, code, UUID.randomUUID()));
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
