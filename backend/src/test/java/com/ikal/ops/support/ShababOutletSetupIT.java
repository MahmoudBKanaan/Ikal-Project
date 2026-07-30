package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class ShababOutletSetupIT extends BaseIntegrationTest {

    private static final UUID SHABAB_BRAND_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000102");

    @Test
    void setsUpPhysicalBranchForSeededShababBrandWithoutRequiringLegalEntity() throws Exception {
        String databaseName = "ikal_shabab_outlet_" + UUID.randomUUID().toString().replace("-", "");
        createIsolatedDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(count(statement, "SELECT count(*) FROM outlets")).isZero();

            UUID outletId = UUID.randomUUID();
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO outlets (
                        id, ikal_company_id, legal_entity_id, brand_id,
                        name_en, name_ar, outlet_type, city, address_en, address_ar, status
                    )
                    SELECT ?, brand.ikal_company_id, NULL, brand.id,
                           'SHabab Riyadh Branch', 'فرع شباب الرياض',
                           'PHYSICAL_BRANCH', 'Riyadh',
                           'Riyadh', 'الرياض', 'ACTIVE'
                    FROM brands brand
                    WHERE brand.brand_code = 'SHABAB'
                    """)) {
                insert.setObject(1, outletId);
                assertThat(insert.executeUpdate()).isEqualTo(1);
            }

            try (PreparedStatement query = connection.prepareStatement("""
                    SELECT outlet.id,
                           outlet.ikal_company_id,
                           outlet.legal_entity_id,
                           outlet.brand_id,
                           outlet.name_en,
                           outlet.name_ar,
                           outlet.outlet_type,
                           outlet.city,
                           outlet.status,
                           brand.brand_code,
                           brand.name_en AS brand_name,
                           company.code AS company_code
                    FROM outlets outlet
                    JOIN brands brand ON brand.id = outlet.brand_id
                    JOIN ikal_companies company ON company.id = outlet.ikal_company_id
                    WHERE outlet.id = ?
                    """)) {
                query.setObject(1, outletId);
                try (ResultSet result = query.executeQuery()) {
                    assertThat(result.next()).isTrue();
                    assertThat(result.getObject("id", UUID.class)).isEqualTo(outletId);
                    assertThat(result.getObject("brand_id", UUID.class)).isEqualTo(SHABAB_BRAND_ID);
                    assertThat(result.getObject("legal_entity_id")).isNull();
                    assertThat(result.getString("name_en")).isEqualTo("SHabab Riyadh Branch");
                    assertThat(result.getString("name_ar")).isEqualTo("فرع شباب الرياض");
                    assertThat(result.getString("outlet_type")).isEqualTo("PHYSICAL_BRANCH");
                    assertThat(result.getString("city")).isEqualTo("Riyadh");
                    assertThat(result.getString("status")).isEqualTo("ACTIVE");
                    assertThat(result.getString("brand_code")).isEqualTo("SHABAB");
                    assertThat(result.getString("brand_name")).isEqualTo("SHabab");
                    assertThat(result.getString("company_code")).isEqualTo("IKAL");
                    assertThat(result.next()).isFalse();
                }
            }
        }
    }

    private static long count(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }
}
