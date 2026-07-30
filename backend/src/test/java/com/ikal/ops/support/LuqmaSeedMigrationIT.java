package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class LuqmaSeedMigrationIT extends BaseIntegrationTest {

    @Test
    void allMigrationsSeedLuqmaAsAnActiveCurrentBrand() throws Exception {
        String databaseName = "ikal_luqma_seed_" + UUID.randomUUID().toString().replace("-", "");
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
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        """
                        SELECT id, ikal_company_id, legal_entity_id, name_en, name_ar,
                               brand_code, positioning, status
                        FROM brands
                        WHERE brand_code = 'LUQMA'
                        """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getObject("id", UUID.class))
                    .isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000104"));
            assertThat(result.getObject("ikal_company_id", UUID.class)).isNotNull();
            assertThat(result.getObject("legal_entity_id", UUID.class)).isNull();
            assertThat(result.getString("name_en")).isEqualTo("Luqma");
            assertThat(result.getString("name_ar")).isEqualTo("لقمة");
            assertThat(result.getString("brand_code")).isEqualTo("LUQMA");
            assertThat(result.getString("positioning")).isEqualTo("PREMIUM");
            assertThat(result.getString("status")).isEqualTo("ACTIVE");
            assertThat(result.next()).isFalse();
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
