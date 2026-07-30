package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class DefaultSystemAdminRoleSeedIT extends BaseIntegrationTest {

    private static final Set<String> REQUIRED_TECHNICAL_PERMISSIONS = Set.of(
            "system.admin",
            "audit.event.read",
            "audit.security_event.read",
            "audit.security_event.resolve",
            "security.permission.manage",
            "security.role.manage",
            "security.scope.manage",
            "security.user.manage",
            "config.manage",
            "integration.provider.manage");

    @Test
    void migrationsSeedOneSystemAdminWithTechnicalPermissionsOnly() throws Exception {
        String databaseName = "ikal_default_system_admin_" + UUID.randomUUID().toString().replace("-", "");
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
                                    + "'00000000-0000-0000-0000-000000000001' AND code = 'system.admin' "
                                    + "AND name_en = 'System Admin' AND name_ar = 'مدير النظام' AND status = 'ACTIVE'"))
                    .isEqualTo(1L);

            for (String permission : REQUIRED_TECHNICAL_PERMISSIONS) {
                assertThat(count(statement,
                                """
                                SELECT count(*)
                                FROM roles role
                                JOIN role_permissions rp ON rp.role_id = role.id
                                JOIN permissions permission ON permission.id = rp.permission_id
                                WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
                                  AND role.code = 'system.admin'
                                  AND permission.code = '%s'
                                """.formatted(permission)))
                        .as("Missing System Admin technical permission %s", permission)
                        .isEqualTo(1L);
            }

            assertThat(count(statement,
                            """
                            SELECT count(*)
                            FROM roles role
                            JOIN role_permissions rp ON rp.role_id = role.id
                            JOIN permissions permission ON permission.id = rp.permission_id
                            WHERE role.ikal_company_id = '00000000-0000-0000-0000-000000000001'
                              AND role.code = 'system.admin'
                              AND (
                                  permission.domain IN (
                                      'accounting', 'payroll', 'hr', 'legal_entity', 'orders',
                                      'payment', 'customer', 'wallet', 'loyalty', 'inventory',
                                      'purchasing', 'waste'
                                  )
                                  OR permission.action IN (
                                      'approve', 'pay', 'post', 'reverse', 'refund'
                                  )
                              )
                            """))
                    .as("System Admin must not inherit financial, HR-sensitive, legal, or approval operations")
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
