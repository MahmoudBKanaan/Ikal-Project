package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class SkbV3SchemaAlignmentMigrationIT extends BaseIntegrationTest {

    @Test
    void v27AlignsLegacySchemaAndDataWithSkbV3() throws Exception {
        String databaseName = "ikal_skb_v3_alignment_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway preAlignment = flyway(jdbcUrl, "26");
        preAlignment.migrate();

        UUID companyId;
        UUID brandId;
        UUID legalEntityId;
        UUID outletId;
        try (Connection connection = connect(jdbcUrl); Statement statement = connection.createStatement()) {
            companyId = insertCompany(statement);
            brandId = insertBrand(statement, companyId, "LEGACY-BRAND");
            legalEntityId = insertLegalEntity(statement, companyId, brandId, "CR-LEGACY");
            outletId = insertOutlet(statement, companyId, legalEntityId, brandId, "Legacy Outlet");
        }

        Flyway alignment = flyway(jdbcUrl, "27");
        alignment.migrate();
        alignment.validate();

        try (Connection connection = connect(jdbcUrl); Statement statement = connection.createStatement()) {
            assertThat(singleUuid(statement, "SELECT legal_entity_id FROM brands WHERE id = '" + brandId + "'"))
                    .as("V27 must backfill the preferred brand-to-legal-entity relationship")
                    .isEqualTo(legalEntityId);
            assertThat(singleUuid(statement, "SELECT brand_id FROM legal_entities WHERE id = '" + legalEntityId + "'"))
                    .as("Legacy relationship remains available during the expand-contract window")
                    .isEqualTo(brandId);
            assertThat(singleUuid(statement, "SELECT legal_entity_id FROM outlets WHERE id = '" + outletId + "'"))
                    .as("Existing outlet ownership must be preserved")
                    .isEqualTo(legalEntityId);

            assertColumnNullable(statement, "brands", "legal_entity_id", true);
            assertColumnNullable(statement, "legal_entities", "brand_id", true);
            assertColumnNullable(statement, "outlets", "legal_entity_id", true);
            assertConstraintExists(statement, "fk_brands_legal_entity");
            assertIndexExists(statement, "ix_brands_legal_entity_id");
            assertIndexExists(statement, "ix_outlets_legal_entity_id");

            UUID unlinkedBrandId = insertBrand(statement, companyId, "UNLINKED-BRAND");
            UUID unlinkedLegalEntityId = insertLegalEntity(statement, companyId, null, "CR-UNLINKED");
            UUID secondOwnedBrandId = insertBrand(statement, companyId, "SECOND-OWNED-BRAND");
            statement.executeUpdate("UPDATE brands SET legal_entity_id = '" + legalEntityId
                    + "' WHERE id = '" + secondOwnedBrandId + "'");
            UUID outletWithoutLegalEntity =
                    insertOutlet(statement, companyId, null, unlinkedBrandId, "Outlet Without Legal Entity");

            assertThat(singleUuid(statement, "SELECT legal_entity_id FROM brands WHERE id = '" + unlinkedBrandId + "'"))
                    .isNull();
            assertThat(singleUuid(
                            statement, "SELECT brand_id FROM legal_entities WHERE id = '" + unlinkedLegalEntityId + "'"))
                    .isNull();
            assertThat(singleUuid(
                            statement, "SELECT legal_entity_id FROM outlets WHERE id = '" + outletWithoutLegalEntity + "'"))
                    .isNull();
            assertThat(singleLong(statement, "SELECT count(*) FROM brands WHERE legal_entity_id = '" + legalEntityId + "'"))
                    .as("One legal entity may own multiple brands")
                    .isEqualTo(2L);
        }

        assertThat(alignment.info().current().getVersion().getVersion()).isEqualTo("27");
    }

    private static Flyway flyway(String jdbcUrl, String target) {
        return Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .target(target)
                .load();
    }

    private static Connection connect(String jdbcUrl) throws Exception {
        return DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = connect(POSTGRES.getJdbcUrl());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }

    private static UUID insertCompany(Statement statement) throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO ikal_companies
                    (name_en, name_ar, code, country_code, timezone, default_currency, status)
                VALUES ('SKB Alignment Company', 'شركة اختبار', 'SKB-ALIGN-%s', 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """.formatted(UUID.randomUUID().toString().substring(0, 8)));
    }

    private static UUID insertBrand(Statement statement, UUID companyId, String code) throws Exception {
        return insertReturningId(
                statement,
                """
                INSERT INTO brands (ikal_company_id, name_en, name_ar, brand_code, brand_type, status)
                VALUES ('%s', '%s', 'علامة اختبار', '%s-%s', 'GENERAL_RESTAURANT', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, code, code, UUID.randomUUID().toString().substring(0, 8)));
    }

    private static UUID insertLegalEntity(Statement statement, UUID companyId, UUID brandId, String cr)
            throws Exception {
        String brandValue = brandId == null ? "NULL" : "'" + brandId + "'";
        return insertReturningId(
                statement,
                """
                INSERT INTO legal_entities
                    (ikal_company_id, brand_id, legal_name_en, legal_name_ar,
                     commercial_registration_number, country_code, status)
                VALUES ('%s', %s, 'SKB Alignment Legal Entity', 'كيان اختبار', '%s-%s', 'SA', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, brandValue, cr, UUID.randomUUID()));
    }

    private static UUID insertOutlet(
            Statement statement, UUID companyId, UUID legalEntityId, UUID brandId, String name) throws Exception {
        String legalEntityValue = legalEntityId == null ? "NULL" : "'" + legalEntityId + "'";
        return insertReturningId(
                statement,
                """
                INSERT INTO outlets
                    (ikal_company_id, legal_entity_id, brand_id, name_en, name_ar, outlet_type, status)
                VALUES ('%s', %s, '%s', '%s', 'فرع اختبار', 'PHYSICAL_BRANCH', 'ACTIVE')
                RETURNING id
                """.formatted(companyId, legalEntityValue, brandId, name));
    }

    private static UUID insertReturningId(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getObject(1, UUID.class);
        }
    }

    private static UUID singleUuid(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getObject(1, UUID.class);
        }
    }

    private static long singleLong(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getLong(1);
        }
    }

    private static void assertColumnNullable(Statement statement, String table, String column, boolean expected)
            throws Exception {
        String sql = "SELECT is_nullable FROM information_schema.columns WHERE table_schema = 'public'"
                + " AND table_name = '" + table + "' AND column_name = '" + column + "'";
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isEqualTo(expected ? "YES" : "NO");
        }
    }

    private static void assertConstraintExists(Statement statement, String constraint) throws Exception {
        assertThat(singleLong(statement, "SELECT count(*) FROM pg_constraint WHERE conname = '" + constraint + "'"))
                .isEqualTo(1L);
    }

    private static void assertIndexExists(Statement statement, String index) throws Exception {
        assertThat(singleLong(statement, "SELECT count(*) FROM pg_indexes WHERE schemaname = 'public'"
                        + " AND indexname = '" + index + "'"))
                .isEqualTo(1L);
    }
}
