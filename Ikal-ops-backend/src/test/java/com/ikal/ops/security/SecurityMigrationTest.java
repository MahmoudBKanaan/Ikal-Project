package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.support.BaseIntegrationTest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SecurityMigrationTest extends BaseIntegrationTest {

    @BeforeEach
    void migrateSchema() {
        Flyway flyway = Flyway.configure()
                .dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();
    }

    @Test
    void securityMigrationsCreateKnowledgeBaseSecurityTablesAndColumns() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            assertThat(columns(statement, "app_users"))
                    .contains(
                            "id",
                            "ikal_company_id",
                            "identity_provider_subject",
                            "email",
                            "phone",
                            "display_name",
                            "status",
                            "mfa_enabled",
                            "last_login_at",
                            "created_at",
                            "created_by",
                            "updated_at",
                            "updated_by",
                            "deleted_at",
                            "deleted_by",
                            "version")
                    .doesNotContain("external_subject", "full_name_en", "full_name_ar");
            assertThat(columns(statement, "roles"))
                    .contains("id", "ikal_company_id", "code", "name_en", "name_ar", "status", "version");
            assertThat(columns(statement, "permissions"))
                    .contains("id", "code", "domain", "resource", "action", "description_en", "description_ar");
            assertThat(columns(statement, "role_permissions"))
                    .contains("id", "role_id", "permission_id", "created_at", "deleted_at", "version");
            assertThat(columns(statement, "user_roles"))
                    .contains("id", "user_id", "role_id", "created_at", "deleted_at", "version");
            assertThat(columns(statement, "access_scopes"))
                    .contains("id", "ikal_company_id", "scope_type", "scope_id", "name_en", "name_ar", "version");
            assertThat(columns(statement, "user_access_scopes"))
                    .contains("id", "user_id", "access_scope_id", "created_at", "deleted_at", "version");
            assertThat(columns(statement, "security_events"))
                    .contains(
                            "id",
                            "ikal_company_id",
                            "actor_user_id",
                            "event_type",
                            "risk_level",
                            "ip_address",
                            "user_agent",
                            "request_id",
                            "created_at",
                            "resolved_at",
                            "resolved_by");
        }
    }

    @Test
    void securityMigrationsCreateScopeAndAssignmentConstraintsAndIndexes() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            assertThat(constraints(statement))
                    .contains(
                            "uq_roles_company_code",
                            "uq_role_permissions_role_permission",
                            "uq_user_roles_user_role",
                            "uq_access_scopes_company_type_scope",
                            "uq_user_access_scopes_user_scope",
                            "ck_app_users_identity_provider_subject_not_blank",
                            "ck_app_users_display_name_not_blank",
                            "ck_permissions_domain_not_blank",
                            "ck_permissions_resource_not_blank",
                            "ck_permissions_action_not_blank",
                            "ck_access_scopes_scope_type_not_blank",
                            "ck_access_scopes_name_en_not_blank",
                            "ck_security_events_event_type_not_blank",
                            "ck_security_events_risk_level_not_blank",
                            "ck_security_events_resolved_by_requires_resolved_at");

            assertThat(indexes(statement))
                    .contains(
                            "ix_app_users_ikal_company_id",
                            "ix_roles_ikal_company_id",
                            "ix_permissions_domain_resource_action",
                            "ix_role_permissions_role_id",
                            "ix_role_permissions_permission_id",
                            "ix_user_roles_user_id",
                            "ix_user_roles_role_id",
                            "ix_access_scopes_ikal_company_id",
                            "ix_access_scopes_scope_lookup",
                            "ix_user_access_scopes_user_id",
                            "ix_user_access_scopes_access_scope_id",
                            "ix_security_events_ikal_company_id_created_at",
                            "ix_security_events_actor_user_id_created_at",
                            "ix_security_events_request_id",
                            "ix_security_events_unresolved");
        }
    }

    @Test
    void postgresEnforcesSecurityMigrationConstraints() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO app_users (
                                ikal_company_id,
                                identity_provider_subject,
                                email,
                                display_name,
                                status
                            )
                            VALUES (
                                '%s',
                                '   ',
                                'invalid-user@example.com',
                                'Invalid User',
                                'ACTIVE'
                            )
                            """.formatted(companyId)))
                    .hasMessageContaining("ck_app_users_identity_provider_subject_not_blank");

            statement.execute(
                    """
                    INSERT INTO roles (ikal_company_id, code, name_en, status)
                    VALUES ('%s', 'security.manager', 'Security Manager', 'ACTIVE')
                    """.formatted(companyId));

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO roles (ikal_company_id, code, name_en, status)
                            VALUES ('%s', 'security.manager', 'Duplicate Security Manager', 'ACTIVE')
                            """.formatted(companyId)))
                    .hasMessageContaining("uq_roles_company_code");
        }
    }

    @Test
    void securitySeedMigrationInsertsDefaultPermissionsFromKnowledgeBase() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet count = statement.executeQuery("SELECT count(*) FROM permissions")) {
                assertThat(count.next()).isTrue();
                assertThat(count.getInt(1)).isEqualTo(167);
            }

            try (ResultSet permissions = statement.executeQuery(
                    """
                    SELECT code, domain, resource, action
                    FROM permissions
                    WHERE code IN (
                        'accounting.cost_center.manage',
                        'accounting.cost_center.read',
                        'ikal.ceo',
                        'organization.company.manage',
                        'organization.company.read',
                        'organization.department.manage',
                        'organization.department.read',
                        'security.user.manage',
                        'security.role.manage',
                        'security.scope.manage',
                        'security.permission.manage',
                        'system.admin',
                        'orders.order.read',
                        'payroll.run.approve'
                    )
                    ORDER BY code
                    """)) {
                assertThat(readPermissionRows(permissions))
                        .containsExactly(
                                "accounting.cost_center.manage|accounting|cost_center|manage",
                                "accounting.cost_center.read|accounting|cost_center|read",
                                "ikal.ceo|ikal|ceo|access",
                                "orders.order.read|orders|order|read",
                                "organization.company.manage|organization|company|manage",
                                "organization.company.read|organization|company|read",
                                "organization.department.manage|organization|department|manage",
                                "organization.department.read|organization|department|read",
                                "payroll.run.approve|payroll|run|approve",
                                "security.permission.manage|security|permission|manage",
                                "security.role.manage|security|role|manage",
                                "security.scope.manage|security|scope|manage",
                                "security.user.manage|security|user|manage",
                                "system.admin|system|admin|access");
            }
        }
    }

    @Test
    void securitySeedMigrationInsertsDefaultRolesWithoutUserAssignments() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet roles = statement.executeQuery(
                    """
                    SELECT role.code, role.name_en, role.status, company.code AS company_code
                    FROM roles role
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code IN ('ceo', 'system.admin')
                    ORDER BY role.code
                    """)) {
                assertThat(readRoleRows(roles))
                        .containsExactly(
                                "ceo|CEO|ACTIVE|IKAL",
                                "system.admin|System Admin|ACTIVE|IKAL");
            }

            try (ResultSet rolePermissions = statement.executeQuery(
                    """
                    SELECT role.code AS role_code, permission.code AS permission_code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'system.admin'
                    ORDER BY role.code, permission.code
                    """)) {
                assertThat(readRolePermissionRows(rolePermissions))
                        .containsExactly(
                                "system.admin|analytics.metric_definition.manage",
                                "system.admin|analytics.metric_definition.read",
                                "system.admin|attendance.device.manage",
                                "system.admin|attendance.device.read",
                                "system.admin|attendance.raw_event.read",
                                "system.admin|audit.security.read",
                                "system.admin|integration.provider.manage",
                                "system.admin|integration.provider.read",
                                "system.admin|integration.webhook.read",
                                "system.admin|organization.company.manage",
                                "system.admin|organization.company.read",
                                "system.admin|platform.sales_channel.manage",
                                "system.admin|platform.sales_channel.read",
                                "system.admin|security.permission.manage",
                                "system.admin|security.permission.read",
                                "system.admin|security.role.manage",
                                "system.admin|security.role.read",
                                "system.admin|security.scope.manage",
                                "system.admin|security.scope.read",
                                "system.admin|security.user.manage",
                                "system.admin|security.user.read",
                                "system.admin|social.account.connect",
                                "system.admin|social.account.read",
                                "system.admin|system.admin",
                                "system.admin|zatca.profile.manage",
                                "system.admin|zatca.profile.read",
                                "system.admin|zatca.submission.read",
                                "system.admin|zatca.submission.retry");
            }

            try (ResultSet userRoles = statement.executeQuery("SELECT count(*) FROM user_roles")) {
                assertThat(userRoles.next()).isTrue();
                assertThat(userRoles.getInt(1)).isZero();
            }
        }
    }

    @Test
    void systemAdminRoleSeedReceivesTechnicalConfigurationPermissionsWithoutFinancialApprovals() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet representativePermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'system.admin'
                      AND permission.code IN (
                          'system.admin',
                          'security.permission.manage',
                          'platform.sales_channel.manage',
                          'integration.provider.manage',
                          'integration.webhook.read',
                          'attendance.device.manage',
                          'social.account.connect',
                          'analytics.metric_definition.manage',
                          'zatca.profile.manage',
                          'zatca.submission.retry'
                      )
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(representativePermissions, "code"))
                        .containsExactly(
                                "analytics.metric_definition.manage",
                                "attendance.device.manage",
                                "integration.provider.manage",
                                "integration.webhook.read",
                                "platform.sales_channel.manage",
                                "security.permission.manage",
                                "social.account.connect",
                                "system.admin",
                                "zatca.profile.manage",
                                "zatca.submission.retry");
            }

            try (ResultSet approvalPermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'system.admin'
                      AND permission.action IN ('approve', 'approve_difference', 'pay', 'post', 'reverse')
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(approvalPermissions, "code")).isEmpty();
            }
        }
    }

    @Test
    void ceoRoleSeedReceivesAllBusinessPermissionsWithoutTechnicalAdministration() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet missingBusinessPermissions = statement.executeQuery(
                    """
                    SELECT count(*)
                    FROM permissions permission
                    WHERE permission.domain NOT IN ('audit', 'security', 'system')
                      AND permission.code <> 'system.admin'
                      AND NOT EXISTS (
                          SELECT 1
                          FROM role_permissions role_permission
                          JOIN roles role ON role.id = role_permission.role_id
                          JOIN ikal_companies company ON company.id = role.ikal_company_id
                          WHERE company.code = 'IKAL'
                            AND role.code = 'ceo'
                            AND role_permission.permission_id = permission.id
                      )
                    """)) {
                assertThat(missingBusinessPermissions.next()).isTrue();
                assertThat(missingBusinessPermissions.getInt(1)).isZero();
            }

            try (ResultSet technicalPermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'ceo'
                      AND (
                          permission.domain IN ('audit', 'security', 'system')
                          OR permission.code = 'system.admin'
                      )
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(technicalPermissions, "code")).isEmpty();
            }

            try (ResultSet representativeBusinessPermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'ceo'
                      AND permission.code IN (
                          'ikal.ceo',
                          'analytics.executive.read',
                          'orders.order.read',
                          'payroll.run.approve',
                          'vat.report.approve',
                          'zatca.submission.retry'
                      )
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(representativeBusinessPermissions, "code"))
                        .containsExactly(
                                "analytics.executive.read",
                                "ikal.ceo",
                                "orders.order.read",
                                "payroll.run.approve",
                                "vat.report.approve",
                                "zatca.submission.retry");
            }
        }
    }

    private Connection openConnection() throws Exception {
        return DriverManager.getConnection(postgresJdbcUrl(), postgresUsername(), postgresPassword());
    }

    private static UUID insertCompany(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                INSERT INTO ikal_companies (
                    name_en,
                    name_ar,
                    code,
                    country_code,
                    timezone,
                    default_currency,
                    status
                )
                VALUES (
                    'Security Migration Company',
                    'Security Migration Company AR',
                    'SEC-MIG-%s',
                    'SA',
                    'Asia/Riyadh',
                    'SAR',
                    'ACTIVE'
                )
                RETURNING id
                """.formatted(UUID.randomUUID()))) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getObject("id", UUID.class);
        }
    }

    private static List<String> columns(Statement statement, String tableName) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = '%s'
                """.formatted(tableName))) {
            return readStringColumn(resultSet, "column_name");
        }
    }

    private static List<String> constraints(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT conname
                FROM pg_constraint
                WHERE connamespace = 'public'::regnamespace
                """)) {
            return readStringColumn(resultSet, "conname");
        }
    }

    private static List<String> indexes(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT indexname
                FROM pg_indexes
                WHERE schemaname = 'public'
                """)) {
            return readStringColumn(resultSet, "indexname");
        }
    }

    private static List<String> readStringColumn(ResultSet resultSet, String columnName) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString(columnName));
        }
        return values;
    }

    private static List<String> readPermissionRows(ResultSet resultSet) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString("code")
                    + "|" + resultSet.getString("domain")
                    + "|" + resultSet.getString("resource")
                    + "|" + resultSet.getString("action"));
        }
        return values;
    }

    private static List<String> readRoleRows(ResultSet resultSet) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString("code")
                    + "|" + resultSet.getString("name_en")
                    + "|" + resultSet.getString("status")
                    + "|" + resultSet.getString("company_code"));
        }
        return values;
    }

    private static List<String> readRolePermissionRows(ResultSet resultSet) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString("role_code") + "|" + resultSet.getString("permission_code"));
        }
        return values;
    }
}
