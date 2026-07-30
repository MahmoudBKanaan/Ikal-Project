package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class SeedRolePermissionsLeastPrivilegeIT extends BaseIntegrationTest {

    @Test
    void migratedRolePermissionStatePreservesCeoAndSystemAdminBoundaries() throws Exception {
        String databaseName = "ikal_role_least_privilege_" + UUID.randomUUID().toString().replace("-", "");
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
            assertThat(count(statement, "SELECT count(*) FROM roles WHERE code IN ('ceo', 'system.admin')"))
                    .isEqualTo(2L);
            assertThat(count(statement, permissionCountSql("ceo"))).isPositive();
            assertThat(count(statement, permissionCountSql("system.admin"))).isPositive();

            assertThat(count(statement,
                            forbiddenPermissionCountSql("ceo", "permission.domain IN ('audit', 'security', 'system')")))
                    .isZero();
            assertThat(count(statement,
                            forbiddenPermissionCountSql(
                                    "system.admin",
                                    """
                                    permission.domain IN (
                                        'accounting', 'payroll', 'hr', 'legal_entity', 'orders',
                                        'payment', 'customer', 'wallet', 'loyalty', 'inventory',
                                        'purchasing', 'waste'
                                    ) OR permission.action IN ('approve', 'pay', 'post', 'reverse', 'refund')
                                    """)))
                    .isZero();
            assertThat(count(statement, "SELECT count(*) FROM user_roles")).isZero();
            assertThat(count(statement, "SELECT count(*) FROM user_access_scopes")).isZero();
        }
    }

    private static String permissionCountSql(String roleCode) {
        return """
                SELECT count(*)
                FROM roles role
                JOIN role_permissions rp ON rp.role_id = role.id
                WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
                  AND role.code = '%s'
                """.formatted(roleCode);
    }

    private static String forbiddenPermissionCountSql(String roleCode, String predicate) {
        return """
                SELECT count(*)
                FROM roles role
                JOIN role_permissions rp ON rp.role_id = role.id
                JOIN permissions permission ON permission.id = rp.permission_id
                WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
                  AND role.code = '%s'
                  AND (%s)
                """.formatted(roleCode, predicate);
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
