package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class DefaultCompanyAccessScopeSeedIT extends BaseIntegrationTest {

    private static final UUID COMPANY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SCOPE_ID = UUID.fromString("00000000-0000-0000-0000-000000000201");

    @Test
    void migrationsSeedExactlyOneDefaultIkalCompanyScope() throws Exception {
        String databaseName = "ikal_default_company_scope_" + UUID.randomUUID().toString().replace("-", "");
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
                        SELECT id, ikal_company_id, scope_type, scope_id, name_en, name_ar,
                               deleted_at, deleted_by
                        FROM access_scopes
                        WHERE ikal_company_id = '00000000-0000-0000-0000-000000000001'
                          AND scope_type = 'IKAL_COMPANY'
                          AND scope_id = '00000000-0000-0000-0000-000000000001'
                        """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getObject("id", UUID.class)).isEqualTo(SCOPE_ID);
            assertThat(result.getObject("ikal_company_id", UUID.class)).isEqualTo(COMPANY_ID);
            assertThat(result.getString("scope_type")).isEqualTo("IKAL_COMPANY");
            assertThat(result.getObject("scope_id", UUID.class)).isEqualTo(COMPANY_ID);
            assertThat(result.getString("name_en")).isEqualTo("Ikal Company");
            assertThat(result.getString("name_ar")).isEqualTo("شركة إكال");
            assertThat(result.getObject("deleted_at")).isNull();
            assertThat(result.getObject("deleted_by")).isNull();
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
