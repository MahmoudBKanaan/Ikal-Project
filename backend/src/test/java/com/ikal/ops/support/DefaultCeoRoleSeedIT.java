package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class DefaultCeoRoleSeedIT extends BaseIntegrationTest {

    @Test
    void migrationsSeedOneActiveCeoRoleWithAllBusinessPermissionsOnly() throws Exception {
        String databaseName = "ikal_default_ceo_role_" + UUID.randomUUID().toString().replace("-", "");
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
            assertThat(count(statement,
                            "SELECT count(*) FROM roles WHERE ikal_company_id = "
                                    + "'00000000-0000-0000-0000-000000000001' AND code = 'ceo' "
                                    + "AND name_en = 'CEO' AND name_ar = 'الرئيس التنفيذي' AND status = 'ACTIVE'"))
                    .isEqualTo(1L);

            assertThat(count(statement,
                            """
                            SELECT count(*)
                            FROM permissions permission
                            WHERE permission.domain NOT IN ('audit', 'security', 'system')
                              AND permission.code <> 'system.admin'
                              AND permission.code <> 'integration.payload.raw.read'
                              AND NOT EXISTS (
                                  SELECT 1
                                  FROM roles role
                                  JOIN role_permissions rp ON rp.role_id = role.id
                                  WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
                                    AND role.code = 'ceo'
                                    AND rp.permission_id = permission.id
                              )
                            """))
                    .as("CEO must receive every seeded business permission")
                    .isZero();

            assertThat(count(statement,
                            """
                            SELECT count(*)
                            FROM roles role
                            JOIN role_permissions rp ON rp.role_id = role.id
                            JOIN permissions permission ON permission.id = rp.permission_id
                            WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
                              AND role.code = 'ceo'
                              AND permission.domain IN ('audit', 'security', 'system')
                            """))
                    .as("CEO role must not inherit technical administration")
                    .isZero();

            assertThat(count(statement, "SELECT count(*) FROM user_roles")).isZero();
        }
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
