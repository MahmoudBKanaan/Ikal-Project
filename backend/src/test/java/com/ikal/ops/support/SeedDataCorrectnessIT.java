package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class SeedDataCorrectnessIT extends BaseIntegrationTest {

    @Test
    void completeMigrationChainProducesCorrectSkbSeedData() throws Exception {
        String databaseName = "ikal_seed_correctness_" + UUID.randomUUID().toString().replace("-", "");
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
            assertCanonicalCompany(statement);
            assertCurrentBrands(statement);
            assertCompanyScope(statement);
            assertSalesChannels(statement);
            assertSecurityCatalog(statement);
            assertSeedRelationshipsAreValid(statement);
        }
    }

    private static void assertCanonicalCompany(Statement statement) throws Exception {
        try (ResultSet result = statement.executeQuery(
                """
                SELECT id, name_en, code, country_code, timezone, default_currency, status
                FROM ikal_companies
                """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getObject("id", UUID.class))
                    .isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000001"));
            assertThat(result.getString("name_en")).isEqualTo("Ikal");
            assertThat(result.getString("code")).isEqualTo("IKAL");
            assertThat(result.getString("country_code")).isEqualTo("SA");
            assertThat(result.getString("timezone")).isEqualTo("Asia/Riyadh");
            assertThat(result.getString("default_currency")).isEqualTo("SAR");
            assertThat(result.getString("status")).isEqualTo("ACTIVE");
            assertThat(result.next()).isFalse();
        }
    }

    private static void assertCurrentBrands(Statement statement) throws Exception {
        Map<String, String> expected = Map.of(
                "SHHALA", "SH’Hala",
                "SHABAB", "SHabab",
                "CHEESYPAL", "CheesyPal",
                "LUQMA", "Luqma");
        Map<String, String> actual = new LinkedHashMap<>();

        try (ResultSet result = statement.executeQuery(
                "SELECT brand_code, name_en, status FROM brands ORDER BY brand_code")) {
            while (result.next()) {
                actual.put(result.getString("brand_code"), result.getString("name_en"));
                assertThat(result.getString("status")).isEqualTo("ACTIVE");
            }
        }
        assertThat(actual).containsExactlyInAnyOrderEntriesOf(expected);
        assertThat(actual.values()).doesNotContain("LasTapas", "Papel", "Tillit");
    }

    private static void assertCompanyScope(Statement statement) throws Exception {
        assertThat(count(statement,
                        """
                        SELECT count(*)
                        FROM access_scopes
                        WHERE id = '00000000-0000-0000-0000-000000000201'
                          AND ikal_company_id = '00000000-0000-0000-0000-000000000001'
                          AND scope_type = 'IKAL_COMPANY'
                          AND scope_id = '00000000-0000-0000-0000-000000000001'
                          AND deleted_at IS NULL
                        """))
                .isEqualTo(1L);
        assertThat(count(statement, "SELECT count(*) FROM access_scopes")).isEqualTo(1L);
    }

    private static void assertSalesChannels(Statement statement) throws Exception {
        Map<String, String> expected = Map.of(
                "IKAL_APP", "ACTIVE",
                "IN_BRANCH", "ACTIVE",
                "DRIVE_THROUGH", "ACTIVE",
                "PHONE", "ACTIVE",
                "WHATSAPP", "ACTIVE",
                "HUNGERSTATION", "INACTIVE",
                "JAHEZ", "INACTIVE");
        Map<String, String> expectedTypes = Map.of(
                "IKAL_APP", "PUBLIC",
                "IN_BRANCH", "PUBLIC",
                "DRIVE_THROUGH", "PUBLIC",
                "PHONE", "PUBLIC",
                "WHATSAPP", "PUBLIC",
                "HUNGERSTATION", "PLATFORM",
                "JAHEZ", "PLATFORM");
        Map<String, String> actual = new LinkedHashMap<>();

        try (ResultSet result = statement.executeQuery(
                "SELECT code, name_en, name_ar, type, status FROM sales_channels ORDER BY code")) {
            while (result.next()) {
                String code = result.getString("code");
                actual.put(code, result.getString("status"));
                assertThat(result.getString("name_en")).isNotBlank();
                assertThat(result.getString("name_ar")).isNotBlank();
                assertThat(expectedTypes).containsKey(code);
                assertThat(result.getString("type")).isEqualTo(expectedTypes.get(code));
            }
        }
        assertThat(actual).containsExactlyInAnyOrderEntriesOf(expected);
    }

    private static void assertSecurityCatalog(Statement statement) throws Exception {
        assertThat(count(statement,
                        """
                        SELECT count(*)
                        FROM roles
                        WHERE ikal_company_id = '00000000-0000-0000-0000-000000000001'
                          AND code IN ('ceo', 'system.admin')
                          AND status = 'ACTIVE'
                        """))
                .isEqualTo(2L);
        assertThat(count(statement, "SELECT count(*) FROM roles")).isEqualTo(2L);
        assertThat(count(statement,
                        """
                        SELECT count(*)
                        FROM permissions
                        WHERE code IN (
                            'system.admin',
                            'organization.company.read',
                            'brand.manage',
                            'platform.sales_channel.read',
                            'platform.sales_channel.manage'
                        )
                        """))
                .isEqualTo(5L);
        assertThat(count(statement,
                        """
                        SELECT count(*)
                        FROM role_permissions rp
                        JOIN roles r ON r.id = rp.role_id
                        JOIN permissions p ON p.id = rp.permission_id
                        WHERE r.code = 'system.admin'
                          AND (p.domain IN ('accounting', 'payroll', 'hr', 'legal_entity', 'orders', 'payment')
                               OR p.action IN ('approve', 'pay', 'post', 'reverse', 'refund'))
                        """))
                .isZero();
        assertThat(count(statement,
                        """
                        SELECT count(*)
                        FROM role_permissions rp
                        JOIN roles r ON r.id = rp.role_id
                        JOIN permissions p ON p.id = rp.permission_id
                        WHERE r.code = 'ceo'
                          AND (p.domain IN ('audit', 'security', 'system') OR p.code = 'system.admin')
                        """))
                .isZero();
    }

    private static void assertSeedRelationshipsAreValid(Statement statement) throws Exception {
        assertThat(count(statement,
                        """
                        SELECT count(*)
                        FROM role_permissions rp
                        LEFT JOIN roles r ON r.id = rp.role_id
                        LEFT JOIN permissions p ON p.id = rp.permission_id
                        WHERE r.id IS NULL OR p.id IS NULL
                        """))
                .isZero();
        assertThat(count(statement,
                        """
                        SELECT count(*)
                        FROM brands b
                        LEFT JOIN ikal_companies c ON c.id = b.ikal_company_id
                        WHERE c.id IS NULL
                        """))
                .isZero();
    }

    private static long count(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getLong(1);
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
